# 博客架构图再生（fireworks-tech-graph）

源：本目录 `*.json`（schema v1，Style 1 Flat Icon，`text_policy: strict`）。
派生：`*.svg` / `*.png` 与上层 `doc/blog/<name>.png|svg`。勿手改派生图。
拓扑证据：`../c4/*.dot` 与 `bluewhale.structurizr.dsl`。

## 再生

```bash
SKILL_ROOT=~/.qoder/skills/fireworks-tech-graph
D="$(cd "$(dirname "$0")" && pwd)"
for n in global core app support evolution case; do
  python3 "$SKILL_ROOT/scripts/fireworks.py" validate architecture "$D/$n.json"
  python3 "$SKILL_ROOT/scripts/fireworks.py" render architecture "$D/$n.json" "$D/$n.svg" --report "$D/$n.layout.json"
  python3 "$SKILL_ROOT/scripts/fireworks.py" check "$D/$n.svg"
done
for n in knowledge retrieval loop; do
  python3 "$SKILL_ROOT/scripts/fireworks.py" validate flowchart "$D/$n.json"
  python3 "$SKILL_ROOT/scripts/fireworks.py" render flowchart "$D/$n.json" "$D/$n.svg" --report "$D/$n.layout.json"
  python3 "$SKILL_ROOT/scripts/fireworks.py" check "$D/$n.svg"
done
# PNG：本机无 cairosvg/rsvg，用 skill 的浏览器兜底（系统 Chrome，@2x，CJK 友好）
npm install --prefix /tmp/fireworks-puppeteer --registry=https://registry.npmjs.org \
  --ignore-scripts --no-save --package-lock=false puppeteer-core@25.3.0
NODE_PATH=/tmp/fireworks-puppeteer/node_modules node "$SKILL_ROOT/scripts/svg2png.js" "$D"
# 发布到博客
for n in global core app knowledge retrieval support evolution loop case; do
  cp "$D/$n.png" "$D/../$n.png"; cp "$D/$n.svg" "$D/../$n.svg"
done
```

## 布局约定

- 端口槽按箭头 id 字母序分配：fan-in/fan-out 的 id 前缀（a1_/a2_、a_c1_…）必须与空间顺序一致，否则交叉。
- 走廊用 `corridor_x/corridor_y`，取值避开节点 24px 路由 halo；跨层边用目标节点 left 端口。
- `composition` 显式覆盖：`max_bends_per_edge: 3`、`max_total_bends: 30`（global 40）、
  `max_route_stretch: 1.6`；**零交叉与 40px 节点间距保持 showcase 硬门**。
- 节点造型用 `rect/double_rect`；`terminal` 会裁切 sublabel，`cylinder` 装饰线穿字，避免使用。