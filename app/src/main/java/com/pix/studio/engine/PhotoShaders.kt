package com.pix.studio.engine

/**
 * Pure OpenGL ES 3.00 (#version 300 es) GLSL shaders for the PIX 3-pass GPU pipeline:
 *  - Pass 1: Crop, rotation, flip, straighten, radial/circular fisheye, bilateral denoise
 *  - Pass 2: 40-sample Vogel-spiral optical disc bokeh (Circular / Tilt-Shift)
 *  - Pass 3: Chromatic aberration, unsharp mask, clarity, white balance, camera filter color science,
 *            tone controls, vibrance/saturation/skin tone, 8-band precision HSL, split toning,
 *            organic film grain, and smooth elliptical vignette.
 */
object PhotoShaders {

    val FULLSCREEN_VERT = """
        #version 300 es
        precision highp float;
        layout(location = 0) in vec2 aPos;
        layout(location = 1) in vec2 aUv;
        out vec2 vUv;
        void main() {
            vUv = aUv;
            gl_Position = vec4(aPos, 0.0, 1.0);
        }
    """.trimIndent()

    val PASS1_GEOMETRY_DENOISE_FRAG = """
        #version 300 es
        precision highp float;
        in vec2 vUv;
        out vec4 fragColor;

        uniform sampler2D uTex;
        uniform vec2 uTexSize;
        uniform vec2 uOutSize;
        uniform float uQuarterTurns;
        uniform float uFlipX;
        uniform float uStraightenRad;
        uniform float uFisheyeStrength;
        uniform float uFisheyeCircular;
        uniform vec2 uFisheyeCenter;
        uniform float uDenoise;

        // Clean exact crop + transform mapper
        vec2 mapUv(vec2 uv, out float vignetteMask) {
            vignetteMask = 1.0;
            vec2 p = uv - 0.5;
            float outAspect = uOutSize.x / max(uOutSize.y, 1.0);
            p.x *= outAspect;

            if (uFisheyeStrength > 0.001) {
                vec2 centerP = (uFisheyeCenter - 0.5) * vec2(outAspect, 1.0);
                vec2 d = p - centerP;
                float r = length(d);
                if (uFisheyeCircular > 0.5) {
                    float circleR = min(outAspect, 1.0) * 0.49;
                    float rn = r / max(circleR, 0.001);
                    if (rn > 1.0) {
                        vignetteMask = 0.0;
                        return vec2(0.5);
                    }
                    vignetteMask = smoothstep(1.0, 0.96, rn);
                    float warp = 1.0 + uFisheyeStrength * 1.15;
                    float targetRn = sin(rn * 1.5707963 * 0.92) / sin(1.5707963 * 0.92);
                    float blendedRn = mix(rn, targetRn * pow(max(rn, 0.0), 0.72 + uFisheyeStrength * 0.25), clamp(uFisheyeStrength, 0.0, 1.0));
                    float s = (rn > 0.0001) ? (blendedRn / rn) : 1.0;
                    p = centerP + d * (s * mix(1.0, 0.88, clamp(warp * 0.15, 0.0, 0.25)));
                } else {
                    float maxDist = length(vec2(outAspect * 0.5, 0.5));
                    float rn = r / max(maxDist, 0.001);
                    float k = uFisheyeStrength * 0.88;
                    float zoom = 1.0 / (1.0 + k * 0.62);
                    p = centerP + d * (zoom * (1.0 + k * rn * rn));
                }
            }

            // Undo output aspect into unit box [-0.5..0.5]
            p.x /= outAspect;

            // Straighten rotation
            if (abs(uStraightenRad) > 0.0005) {
                float c = cos(uStraightenRad);
                float s = sin(uStraightenRad);
                vec2 q = vec2(p.x * outAspect, p.y);
                float absC = abs(c);
                float absS = abs(s);
                float scaleFactor = max(
                    absC + absS / max(outAspect, 0.01),
                    absC + absS * outAspect
                );
                q /= max(scaleFactor, 1.0);
                q = vec2(q.x * c - q.y * s, q.x * s + q.y * c);
                p = vec2(q.x / outAspect, q.y);
            }

            // Fit rotated source image covering output aspect (center-crop)
            int rq = int(floor(uQuarterTurns + 0.5)) % 4;
            if (rq < 0) rq += 4;
            float srcAspect = uTexSize.x / max(uTexSize.y, 1.0);
            float rotAspect = (rq == 1 || rq == 3) ? (1.0 / max(srcAspect, 0.01)) : srcAspect;

            if (outAspect > rotAspect) {
                p.y *= rotAspect / max(outAspect, 0.01);
            } else {
                p.x *= outAspect / max(rotAspect, 0.01);
            }

            // Apply inverse quarter-turn rotation
            vec2 ruv = p;
            if (rq == 1) {
                ruv = vec2(p.y, -p.x);
            } else if (rq == 2) {
                ruv = vec2(-p.x, -p.y);
            } else if (rq == 3) {
                ruv = vec2(-p.y, p.x);
            }

            if (uFlipX > 0.5) {
                ruv.x = -ruv.x;
            }
            return clamp(ruv + 0.5, vec2(0.0), vec2(1.0));
        }

        float luma(vec3 c) {
            return dot(c, vec3(0.2126, 0.7152, 0.0722));
        }

        void main() {
            float circleMask;
            vec2 sampleUv = mapUv(vUv, circleMask);
            if (circleMask <= 0.001) {
                fragColor = vec4(0.0, 0.0, 0.0, 1.0);
                return;
            }

            vec3 centerCol = texture(uTex, sampleUv).rgb;

            if (uDenoise > 0.005) {
                vec2 texel = (1.0 / max(uTexSize, vec2(1.0))) * (1.0 + uDenoise * 1.4);
                float centerL = luma(centerCol);
                float sigmaColor = 0.035 + uDenoise * 0.14;
                float inv2SigmaC = 1.0 / max(2.0 * sigmaColor * sigmaColor, 0.0001);
                vec3 accum = centerCol;
                float wSum = 1.0;

                for (int y = -2; y <= 2; y++) {
                    for (int x = -2; x <= 2; x++) {
                        if (x == 0 && y == 0) continue;
                        vec2 off = vec2(float(x), float(y)) * texel;
                        vec3 sc = texture(uTex, clamp(sampleUv + off, vec2(0.0), vec2(1.0))).rgb;
                        float dl = luma(sc) - centerL;
                        float dist2 = float(x * x + y * y);
                        float spatialW = exp(-dist2 / 4.5);
                        float rangeW = exp(-(dl * dl) * inv2SigmaC);
                        float w = spatialW * rangeW;
                        accum += sc * w;
                        wSum += w;
                    }
                }
                centerCol = mix(centerCol, accum / wSum, clamp(uDenoise * 0.92, 0.0, 1.0));
            }

            // Soft circular optical edge when circular fisheye is active
            centerCol *= circleMask;
            fragColor = vec4(centerCol, 1.0);
        }
    """.trimIndent()

    val PASS2_BOKEH_FRAG = """
        #version 300 es
        precision highp float;
        in vec2 vUv;
        out vec4 fragColor;

        uniform sampler2D uTex;
        uniform vec2 uOutSize;
        uniform float uBokehMode; // 0=OFF, 1=RADIAL, 2=TILT_SHIFT
        uniform float uBokehStrength;
        uniform float uBokehBloom;
        uniform vec2 uFocusPoint;
        uniform float uFocusRadius;
        uniform float uTiltAngleRad;

        float luma(vec3 c) {
            return dot(c, vec3(0.2126, 0.7152, 0.0722));
        }

        float computeCoc(vec2 uv) {
            float aspect = uOutSize.x / max(uOutSize.y, 1.0);
            if (uBokehMode > 0.5 && uBokehMode < 1.5) {
                vec2 d = (uv - uFocusPoint) * vec2(aspect, 1.0);
                return smoothstep(uFocusRadius * 0.45, uFocusRadius * 1.65, length(d));
            } else if (uBokehMode >= 1.5) {
                vec2 d = (uv - uFocusPoint) * vec2(aspect, 1.0);
                vec2 nrm = vec2(-sin(uTiltAngleRad), cos(uTiltAngleRad));
                float perp = abs(dot(d, nrm));
                return smoothstep(uFocusRadius * 0.35, uFocusRadius * 1.55, perp);
            }
            return 0.0;
        }

        void main() {
            vec3 sharp = texture(uTex, vUv).rgb;
            vec3 result = sharp;

            if (uBokehMode > 0.5 && uBokehStrength > 0.005) {
                float coc = computeCoc(vUv) * uBokehStrength;
                if (coc > 0.015) {
                    float aspect = uOutSize.x / max(uOutSize.y, 1.0);
                    float maxRadius = (0.004 + coc * 0.024);
                    vec2 aspectFix = vec2(1.0 / max(aspect, 0.01), 1.0);

                    vec3 accum = sharp;
                    float wSum = 1.0;
                    float goldenAngle = 2.39996323;
                    float bloomPow = 2.0 + uBokehBloom * 2.6;
                    float bloomGain = uBokehBloom * 1.6 * coc;

                    for (int i = 1; i <= 64; i++) {
                        float fi = float(i);
                        float frac = sqrt(fi / 64.0);
                        float theta = fi * goldenAngle;
                        vec2 offset = vec2(cos(theta), sin(theta)) * (frac * maxRadius) * aspectFix;
                        vec2 suv = clamp(vUv + offset, vec2(0.0), vec2(1.0));
                        vec3 sc = texture(uTex, suv).rgb;
                        float sl = luma(sc);
                        // Non-linear highlight weighting creates creamy optical bokeh discs
                        float specW = 1.0 + pow(max(sl - 0.18, 0.0), bloomPow) * bloomGain;
                        accum += sc * specW;
                        wSum += specW;
                    }
                    vec3 blurred = accum / max(wSum, 0.0001);
                    result = mix(sharp, blurred, smoothstep(0.015, 0.12, coc));
                }
            }

            fragColor = vec4(clamp(result, vec3(0.0), vec3(1.0)), 1.0);
        }
    """.trimIndent()

    val PASS3_COLOR_DETAIL_FRAG = """
        #version 300 es
        precision highp float;
        in vec2 vUv;
        out vec4 fragColor;

        uniform sampler2D uTex;
        uniform vec2 uOutSize;

        // Filter parameters
        uniform float uFilterStrength;
        uniform mat3 uFilterMatrix;
        uniform float uFilterWarmth;
        uniform float uFilterTint;
        uniform float uFilterContrast;
        uniform float uFilterBlacks;
        uniform float uFilterShadows;
        uniform float uFilterHighlights;
        uniform float uFilterWhites;
        uniform float uFilterClarity;
        uniform float uFilterSharpness;
        uniform float uFilterSaturation;
        uniform float uFilterFade;
        uniform float uFilterGrain;
        uniform float uFilterVignette;
        uniform float uFilterChromatic;
        uniform float uFilterHalation;
        uniform vec3 uFilterShadowTint;
        uniform vec3 uFilterHighlightTint;
        uniform vec3 uFilterHsl[8];
        uniform float uFilterMono;
        uniform vec3 uFilterMonoWeights;

        // User light adjustments
        uniform float uExposure;
        uniform float uContrast;
        uniform float uHighlights;
        uniform float uShadows;
        uniform float uWhites;
        uniform float uBlacks;
        uniform float uFade;

        // User color adjustments
        uniform float uTemperature;
        uniform float uTint;
        uniform float uVibrance;
        uniform float uSaturation;
        uniform float uSkinTone;

        // User detail & optics
        uniform float uSharpness;
        uniform float uClarity;
        uniform float uGrain;
        uniform float uVignette;
        uniform float uChromatic;
        uniform float uShadowTintHue;
        uniform float uShadowTintStrength;
        uniform float uHighlightTintHue;
        uniform float uHighlightTintStrength;

        // 8-channel user HSL: (hue, sat, lum)
        uniform vec3 uHsl[8];

        float luma(vec3 c) {
            return dot(c, vec3(0.2126, 0.7152, 0.0722));
        }

        vec3 rgbToHsl(vec3 c) {
            float maxC = max(c.r, max(c.g, c.b));
            float minC = min(c.r, min(c.g, c.b));
            float delta = maxC - minC;
            float l = 0.5 * (maxC + minC);
            float s = 0.0;
            float h = 0.0;
            if (delta > 0.00001) {
                s = (l < 0.5) ? (delta / max(maxC + minC, 0.00001)) : (delta / max(2.0 - maxC - minC, 0.00001));
                if (maxC == c.r) {
                    h = mod((c.g - c.b) / delta, 6.0);
                } else if (maxC == c.g) {
                    h = (c.b - c.r) / delta + 2.0;
                } else {
                    h = (c.r - c.g) / delta + 4.0;
                }
                h /= 6.0;
                if (h < 0.0) h += 1.0;
            }
            return vec3(h, s, l);
        }

        float hueToRgb(float p, float q, float t) {
            float tt = t;
            if (tt < 0.0) tt += 1.0;
            if (tt > 1.0) tt -= 1.0;
            if (tt < 0.1666667) return p + (q - p) * 6.0 * tt;
            if (tt < 0.5) return q;
            if (tt < 0.6666667) return p + (q - p) * (0.6666667 - tt) * 6.0;
            return p;
        }

        vec3 hslToRgb(vec3 hsl) {
            float h = fract(hsl.x);
            float s = clamp(hsl.y, 0.0, 1.0);
            float l = clamp(hsl.z, 0.0, 1.0);
            if (s < 0.00001) {
                return vec3(l);
            }
            float q = (l < 0.5) ? (l * (1.0 + s)) : (l + s - l * s);
            float p = 2.0 * l - q;
            return vec3(
                hueToRgb(p, q, h + 0.3333333),
                hueToRgb(p, q, h),
                hueToRgb(p, q, h - 0.3333333)
            );
        }

        float bandWeight(float hDeg, float centerDeg, float widthDeg) {
            float d = abs(hDeg - centerDeg);
            d = min(d, 360.0 - d);
            float t = clamp(1.0 - d / widthDeg, 0.0, 1.0);
            return t * t * (3.0 - 2.0 * t);
        }

        float hash21(vec2 p) {
            p = fract(p * vec2(123.34, 456.21));
            p += dot(p, p + 45.32);
            return fract(p.x * p.y);
        }

        vec3 applyToneControls(
            vec3 col,
            float exposure,
            float contrast,
            float highlights,
            float shadows,
            float whites,
            float blacks,
            float fade
        ) {
            // Exposure in EV-like multiplier
            col *= pow(2.0, exposure * 1.65);

            // Shadows & Highlights with smooth soft knees
            float lum = luma(col);
            float shadowMask = pow(1.0 - clamp(lum, 0.0, 1.0), 2.1);
            float highMask = pow(clamp(lum, 0.0, 1.0), 2.1);
            col += col * (shadows * 0.65 * shadowMask) + vec3(shadows * 0.14 * shadowMask);
            col += vec3(highlights * 0.34 * highMask);

            // Whites & Blacks endpoint shifts
            float whiteMask = smoothstep(0.45, 1.0, lum);
            float blackMask = 1.0 - smoothstep(0.0, 0.45, lum);
            col += vec3(whites * 0.25 * whiteMask);
            col += vec3(blacks * 0.22 * blackMask);

            // Smooth S-curve contrast around mid-gray
            if (abs(contrast) > 0.001) {
                float c = contrast * 0.72;
                col = (col - 0.5) * (1.0 + c) + 0.5;
            }

            // Analog fade lifts blacks cleanly
            if (fade > 0.001) {
                float lift = fade * 0.13;
                col = col * (1.0 - lift * 0.65) + vec3(lift);
            }

            return clamp(col, vec3(0.0), vec3(1.0));
        }

        vec3 applyHslBands(vec3 col, vec3 bands[8], float skinShift) {
            vec3 hsl = rgbToHsl(col);
            if (hsl.y < 0.015) return col;
            float hDeg = hsl.x * 360.0;

            float centers[8] = float[8](0.0, 30.0, 60.0, 120.0, 180.0, 222.0, 275.0, 322.0);
            float widths[8] = float[8](34.0, 34.0, 38.0, 56.0, 48.0, 52.0, 48.0, 42.0);

            float dH = 0.0;
            float dS = 0.0;
            float dL = 0.0;
            for (int i = 0; i < 8; i++) {
                float w = bandWeight(hDeg, centers[i], widths[i]);
                dH += w * bands[i].x;
                dS += w * bands[i].y;
                dL += w * bands[i].z;
            }

            // Dedicated skin tone warmth/hue control centered on 24° peach/amber
            float skinW = bandWeight(hDeg, 24.0, 28.0);
            dH += skinW * skinShift * 0.035;
            dS += skinW * skinShift * 0.10;
            dL += skinW * skinShift * 0.04;

            // Smooth falloff near pure gray so neutrals never turn blotchy
            float satGuard = smoothstep(0.015, 0.14, hsl.y);
            hsl.x = fract(hsl.x + dH * 0.085 * satGuard);
            hsl.y = clamp(hsl.y * (1.0 + dS * 0.90), 0.0, 1.0);
            hsl.z = clamp(hsl.z + dL * 0.24 * satGuard, 0.0, 1.0);
            return hslToRgb(hsl);
        }

        void main() {
            vec2 texel = 1.0 / max(uOutSize, vec2(1.0));
            vec3 col = texture(uTex, vUv).rgb;

            // 1) Optical radial chromatic aberration (user + camera filter optics)
            float totalChromatic = clamp(uChromatic + uFilterChromatic * uFilterStrength, 0.0, 1.4);
            if (totalChromatic > 0.005) {
                vec2 dir = (vUv - 0.5) * totalChromatic * 0.0095;
                col.r = texture(uTex, clamp(vUv + dir, vec2(0.0), vec2(1.0))).r;
                col.b = texture(uTex, clamp(vUv - dir, vec2(0.0), vec2(1.0))).b;
            }

            // 2) Sharpness (Unsharp Mask) + Local Clarity (micro-contrast)
            float totalSharp = clamp(uSharpness + uFilterSharpness * uFilterStrength, 0.0, 1.5);
            float totalClarity = clamp(uClarity + uFilterClarity * uFilterStrength, -1.0, 1.5);
            if (totalSharp > 0.005 || abs(totalClarity) > 0.005) {
                vec3 blurSmall = (
                    texture(uTex, clamp(vUv + vec2(texel.x, 0.0), vec2(0.0), vec2(1.0))).rgb +
                    texture(uTex, clamp(vUv - vec2(texel.x, 0.0), vec2(0.0), vec2(1.0))).rgb +
                    texture(uTex, clamp(vUv + vec2(0.0, texel.y), vec2(0.0), vec2(1.0))).rgb +
                    texture(uTex, clamp(vUv - vec2(0.0, texel.y), vec2(0.0), vec2(1.0))).rgb
                ) * 0.25;

                if (totalSharp > 0.005) {
                    vec3 detail = col - blurSmall;
                    col = clamp(col + detail * (totalSharp * 1.15), vec3(0.0), vec3(1.0));
                }

                if (abs(totalClarity) > 0.005) {
                    vec2 wide = texel * 5.0;
                    vec3 blurWide = (
                        texture(uTex, clamp(vUv + vec2(wide.x, wide.y), vec2(0.0), vec2(1.0))).rgb +
                        texture(uTex, clamp(vUv + vec2(-wide.x, wide.y), vec2(0.0), vec2(1.0))).rgb +
                        texture(uTex, clamp(vUv + vec2(wide.x, -wide.y), vec2(0.0), vec2(1.0))).rgb +
                        texture(uTex, clamp(vUv + vec2(-wide.x, -wide.y), vec2(0.0), vec2(1.0))).rgb
                    ) * 0.25;
                    float midMask = 4.0 * luma(col) * (1.0 - luma(col));
                    col = clamp(col + (col - blurWide) * (totalClarity * 0.55 * midMask), vec3(0.0), vec3(1.0));
                }
            }

            // 3) White Balance (User Temperature & Tint)
            float temp = uTemperature;
            float tint = uTint;
            if (abs(temp) > 0.001 || abs(tint) > 0.001) {
                col.r += temp * 0.14;
                col.b -= temp * 0.14;
                col.g -= tint * 0.10;
                col.r += tint * 0.05;
                col.b += tint * 0.05;
                col = clamp(col, vec3(0.0), vec3(1.0));
            }

            // 4) Camera Filter Color Science (blended by uFilterStrength)
            if (uFilterStrength > 0.005) {
                vec3 fCol = col;
                // White balance warmth/tint of preset
                fCol.r += uFilterWarmth * 0.12;
                fCol.b -= uFilterWarmth * 0.12;
                fCol.g -= uFilterTint * 0.09;
                fCol.r += uFilterTint * 0.04;
                fCol.b += uFilterTint * 0.04;

                // 3x3 calibration matrix
                fCol = clamp(uFilterMatrix * clamp(fCol, vec3(0.0), vec3(1.0)), vec3(0.0), vec3(1.0));

                // Filter per-channel HSL offsets
                if (uFilterMono < 0.5) {
                    fCol = applyHslBands(fCol, uFilterHsl, 0.0);
                }

                // Filter tone shaping (includes per-camera shadows & whites latitude)
                fCol = applyToneControls(
                    fCol,
                    0.0,
                    uFilterContrast,
                    uFilterHighlights,
                    uFilterShadows,
                    uFilterWhites,
                    uFilterBlacks,
                    uFilterFade
                );

                // Filter split toning
                float fl = luma(fCol);
                fCol += uFilterShadowTint * (1.0 - smoothstep(0.0, 0.58, fl));
                fCol += uFilterHighlightTint * smoothstep(0.42, 1.0, fl);

                // Filter saturation or monochrome
                if (uFilterMono > 0.5) {
                    float m = dot(fCol, uFilterMonoWeights);
                    fCol = vec3(m);
                } else if (abs(uFilterSaturation) > 0.001) {
                    float g = luma(fCol);
                    fCol = mix(vec3(g), fCol, clamp(1.0 + uFilterSaturation, 0.0, 2.0));
                }

                col = mix(col, clamp(fCol, vec3(0.0), vec3(1.0)), clamp(uFilterStrength, 0.0, 1.0));
            }

            // 5) User Tone Controls
            col = applyToneControls(col, uExposure, uContrast, uHighlights, uShadows, uWhites, uBlacks, uFade);

            // 6) User Vibrance (skin-protecting), Saturation & 8-band HSL
            if (abs(uVibrance) > 0.001) {
                float g = luma(col);
                float maxC = max(col.r, max(col.g, col.b));
                float minC = min(col.r, min(col.g, col.b));
                float curSat = maxC - minC;
                vec3 hslTmp = rgbToHsl(col);
                float skinProtect = 1.0 - bandWeight(hslTmp.x * 360.0, 24.0, 26.0) * 0.55;
                float amt = uVibrance * (1.0 - curSat) * 0.92 * skinProtect;
                col = clamp(mix(vec3(g), col, max(0.0, 1.0 + amt)), vec3(0.0), vec3(1.0));
            }

            if (abs(uSaturation) > 0.001) {
                float g = luma(col);
                col = clamp(mix(vec3(g), col, clamp(1.0 + uSaturation, 0.0, 2.0)), vec3(0.0), vec3(1.0));
            }

            col = applyHslBands(col, uHsl, uSkinTone);

            // 7) User Split Toning
            float ul = luma(col);
            if (uShadowTintStrength > 0.005) {
                vec3 sCol = hslToRgb(vec3(uShadowTintHue, 0.65, 0.5));
                float sMask = (1.0 - smoothstep(0.0, 0.55, ul)) * uShadowTintStrength * 0.30;
                col = clamp(mix(col, sCol * (ul + 0.15), sMask), vec3(0.0), vec3(1.0));
            }
            if (uHighlightTintStrength > 0.005) {
                vec3 hCol = hslToRgb(vec3(uHighlightTintHue, 0.60, 0.65));
                float hMask = smoothstep(0.45, 1.0, ul) * uHighlightTintStrength * 0.28;
                col = clamp(mix(col, hCol * (ul * 0.85 + 0.2), hMask), vec3(0.0), vec3(1.0));
            }

            // 7b) Analog film halation glow (red-orange emulsion scatter around bright highlights, e.g. CineStill 800T)
            float totalHalation = clamp(uFilterHalation * uFilterStrength, 0.0, 1.0);
            if (totalHalation > 0.01) {
                vec2 hRad = texel * 7.5;
                float brightAccum = 0.0;
                for (int i = 0; i < 8; i++) {
                    float ang = float(i) * 0.78539816;
                    vec2 ho = vec2(cos(ang), sin(ang)) * hRad;
                    vec3 hs = texture(uTex, clamp(vUv + ho, vec2(0.0), vec2(1.0))).rgb;
                    float hl = luma(hs);
                    brightAccum += smoothstep(0.68, 0.98, hl);
                }
                brightAccum /= 8.0;
                vec3 halationCol = vec3(1.0, 0.24, 0.06);
                col = clamp(col + halationCol * (brightAccum * totalHalation * 0.42), vec3(0.0), vec3(1.0));
            }

            // 8) Organic shadow-weighted 35mm film grain (clumps heavier in shadows like silver halide)
            float totalGrain = clamp(uGrain + uFilterGrain * uFilterStrength, 0.0, 1.2);
            if (totalGrain > 0.005) {
                vec2 grainUv = floor(vUv * uOutSize * 0.72);
                float n = (hash21(grainUv) - 0.5) * 2.0;
                float n2 = (hash21(grainUv * 0.5 + 17.3) - 0.5) * 2.0;
                float filmNoise = mix(n, n2, 0.45);
                float shadowClump = mix(1.32, 0.68, ul);
                float midWeight = (0.28 + 0.72 * (4.0 * ul * (1.0 - ul))) * shadowClump;
                col = clamp(col + vec3(filmNoise * totalGrain * 0.095 * midWeight), vec3(0.0), vec3(1.0));
            }

            // 9) Smooth Elliptical Vignette (user + lens/camera optical vignette)
            float totalVignette = clamp(uVignette + uFilterVignette * uFilterStrength, -1.2, 1.0);
            if (abs(totalVignette) > 0.005) {
                vec2 vp = (vUv - 0.5) * vec2(1.0, 1.0);
                float dist = length(vp) * 1.4142135;
                float vMask = smoothstep(0.45, 1.32, dist);
                if (totalVignette < 0.0) {
                    col *= (1.0 - vMask * abs(totalVignette) * 0.78);
                } else {
                    col = mix(col, vec3(1.0), vMask * totalVignette * 0.58);
                }
            }

            fragColor = vec4(clamp(col, vec3(0.0), vec3(1.0)), 1.0);
        }
    """.trimIndent()
}
