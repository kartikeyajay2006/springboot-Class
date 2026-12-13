# README visuals

The README uses three original, repository-hosted animations with a shared navy, lime, blue and cyan palette. They illustrate the application structure and verified request patterns; they are not a live server dashboard.

| Visual | Animation | Still image |
| :--- | :--- | :--- |
| Floating API layers | [48-frame cover](assets/devconnect-hero-3d.gif) | [PNG](assets/devconnect-hero-3d.png) |
| Isometric architecture flowchart | [64-frame diagram](assets/architecture-3d.gif) | [PNG](assets/architecture-3d.png) |
| Request/response walkthrough | [60-frame walkthrough](assets/api-walkthrough.gif) | [PNG](assets/api-walkthrough.png) |

The architecture uses extruded blocks and an isometric grid for depth. Green packets follow the request path; blue packets return through the same five layers. Text captions and the README's Mermaid diagram provide another way to read that flow.

Each animation has a PNG alternative. The README includes a reduced-motion image source and direct links to the still versions. All three GIFs together are under 400 KB.

## Regenerate

The application does not need Python or Pillow. To regenerate the artwork separately:

```bash
python3 -m venv .local/artwork-env
.local/artwork-env/bin/python -m pip install Pillow
.local/artwork-env/bin/python docs/assets/generate_readme_visuals.py
```

The generator uses the font lookup helper in [`generate_banner.py`](assets/generate_banner.py). It looks for DejaVu, Liberation or Noto fonts in common Linux directories. On another system, set `README_FONT_DIR` to the folder containing one of those families before running it.

The script writes all six files into `docs/assets`. Animation durations are approximately 4.3 seconds for the cover, 5.1 seconds for the architecture and 6 seconds for the walkthrough. They loop continuously.

Source: [`generate_readme_visuals.py`](assets/generate_readme_visuals.py).
