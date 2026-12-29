## PIX v1.5.1

### Correções e Melhorias Principais
- **APK muito mais leve (R8 + Resource Shrinking)**: ativamos minificação de código e remoção de recursos não usados (`material-icons-extended` etc.) para reduzir drasticamente o tamanho do `.apk` e o espaço ocupado no armazenamento do celular.
- **Instalação corrigida ("O app não foi instalado")**: além de aliviar o espaço necessário no celular, o APK agora é assinado com uma chave persistente (`v1`, `v2` e `v3`) validada automaticamente no CI com `apksigner` e `zipalign`.
  > **Importante (somente desta vez):** se você já tiver uma versão antiga do PIX instalada no celular, **desinstale a versão anterior antes de instalar a `v1.5.1`**. A partir desta versão, todas as próximas atualizações serão instaladas normalmente por cima, sem precisar desinstalar.
- **Download direto via GitHub Release**: o arquivo `.apk` assinado agora fica disponível diretamente abaixo em **Assets**, pronto para baixar e instalar em 1 clique.
- **Novo ícone adaptável + Material You**:
  - Faixa superior em gradiente (amarelo → azul → branco) estendida de ponta a ponta (*full-bleed*), sem bordas pretas acima ou nas laterais.
  - Tipografia **PIX** (`Michroma`) maior e bem posicionada na área segura de ícones redondos e squircle (One UI 9).
  - Camada monocromática dedicada para **Material You / Paleta de Cores da One UI 9**.

### Recursos incluídos (desde v1.5.0)
- **174 filtros** em 6 categorias (`Câmeras`, `Retrato`, `Cinema`, `Vintage`, `Sépia`, `P&B`) com pipeline GPU GLES 3.00 completo (grão orgânico, halação, aberração cromática, vinheta, bokeh e fisheye 3D).
- **Colagens** (Polaroids realistas, 2D e molduras clássicas), assistente de rotação, color picker RGB completo e edição de foto com retorno direto.
- **Coleção**, edição em lote de até 10 fotos, histórico de edições por passo, receitas em pastas, data analógica no padrão brasileiro e compartilhamento nativo / "Editar com PIX".
