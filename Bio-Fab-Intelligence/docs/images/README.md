# Diagrams

Professional architecture and workflow diagrams for BioFab Intelligence. Each diagram is provided
as a standalone Mermaid source (`.mmd`) and is embedded inline in the documentation so it renders
directly on GitHub.

| File | Diagram | Embedded in |
|------|---------|-------------|
| `architecture.mmd` | Component / system architecture | [SYSTEM_DESIGN.md](../SYSTEM_DESIGN.md), [ARCHITECTURE.md](../ARCHITECTURE.md) |
| `use-case.mmd` | Use case by role | [SYSTEM_DESIGN.md](../SYSTEM_DESIGN.md) |
| `sequence.mmd` | Dashboard request sequence | [SYSTEM_DESIGN.md](../SYSTEM_DESIGN.md) |
| `module-interaction.mmd` | Backend module interaction | [SYSTEM_DESIGN.md](../SYSTEM_DESIGN.md) |
| `data-flow.mmd` | End-to-end data flow | [DATA_FLOW.md](../DATA_FLOW.md) |
| `ai-workflow.mmd` | AI prediction workflow | [DATA_FLOW.md](../DATA_FLOW.md) |
| `deployment-architecture.mmd` | Deployment topology | [SYSTEM_DESIGN.md](../SYSTEM_DESIGN.md) |

The entity-relationship diagram is maintained at
[`../../database/diagrams/er_diagram.mermaid`](../../database/diagrams/er_diagram.mermaid) and is also
embedded in [SYSTEM_DESIGN.md](../SYSTEM_DESIGN.md).

## Rendering to images

Mermaid renders natively in GitHub Markdown. To export PNG/SVG for slides or print, use the Mermaid
CLI:

```bash
npm install -g @mermaid-js/mermaid-cli
mmdc -i architecture.mmd -o architecture.png
```

Only commit real rendered output and real UI screenshots — do not add fabricated imagery.
