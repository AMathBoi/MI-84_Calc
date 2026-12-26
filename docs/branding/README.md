# MI-84 project icon

The 512px icon is used on Modrinth and packaged with MI-84 1.1. The supplied image is kept unchanged,
including its original pixel edges and graph display.

| File | Size | Use |
|---|---|---|
| [Project icon](mi84-icon-512.png) | 512×512 PNG | Modrinth project icon and source for the packaged icon |
| [Small icon](mi84-icon-256.png) | 256×256 PNG | Compact listings and avatars |
| [Packaged icon](../../mod/src/main/resources/assets/mi84_calc/icon.png) | 512×512 PNG | Fabric mod metadata and in-game mod listings |

The image shows the Block Classic calculator with a graph on its display. The shell comes from the
calculator texture; the graph comes from an [in-game screenshot](../images/graph-v1.0.png).

The original export script is available for reference:

```sh
python3 scripts/build_project_icon.py
```

It requires Pillow and writes the two branding exports. The packaged icon must be updated separately
when a new project icon is chosen. Both exports are below Modrinth's 256 KiB limit.

[Modrinth project description](../../MODRINTH.md) · [Gallery images and captions](../gallery/README.md)
