# MI-84 project icon

| File | Size | Use |
|---|---|---|
| [Project icon](mi84-icon-512.png) | 512×512 PNG | Modrinth project icon |
| [Small icon](mi84-icon-256.png) | 256×256 PNG | Compact listings and avatars |

The icon shows the top of the original Block Classic calculator, including its **MI-84** header,
rounded shell, LCD bezel and first row of keys. The graph display comes from the
[actual v1.0 screenshot](../images/graph-v1.0.png). A dark grey background frames the calculator,
which fills most of the square. The main 512px export uses exact 3× scaling, so the original
lettering keeps evenly sized square pixels. The 256px export uses filtered downsampling for
readability. No AI-generated artwork is used.

Rebuild it with Pillow installed:

```sh
python3 scripts/build_project_icon.py
```

The [build script](../../scripts/build_project_icon.py) leaves the source texture and screenshot unchanged.
Both icon files are below 256 KiB.

Copy [MODRINTH.md](../../MODRINTH.md) into the Modrinth project description and upload the square
icon through the project's settings. The description's screenshot URLs use published v1.0 files.
