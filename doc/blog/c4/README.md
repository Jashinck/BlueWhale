# 架构图证据源（C4 / Graphviz）

本目录是拓扑证据源：`*.dot`（Graphviz）与 `bluewhale.structurizr.dsl`（C4）。
博客成图（`doc/blog/*.png` / `*.svg`）现由 `doc/blog/fireworks/` 的 JSON 图源经
fireworks-tech-graph 渲染，拓扑以本目录为依据。勿手改派生图；改拓扑先改证据源与 JSON。
再生命令见 `../fireworks/README.md`。

## 渲染 DOT → SVG → PNG
```bash
# 1) DOT -> SVG（graphviz wasm）
cd /tmp/gvrender && npm i @hpcc-js/wasm --registry=https://registry.npmjs.org
node render.mjs <此目录绝对路径>
# 2) SVG -> PNG（headless chromium，2x）
python3 /tmp/svg2png.py
```
`render.mjs` 用 `@hpcc-js/wasm/graphviz` 的 `Graphviz.load().layout(dot,"svg","dot")`。
`svg2png.py` 解析 SVG pt 尺寸→px，包装极简 HTML，chromium headless `--screenshot` 2x 输出到 `doc/blog/<name>.png`。

## C4 DSL 预览
用 Qoder 的 Structurizr DSL 查看器打开 `bluewhale.structurizr.dsl`（Context/Containers/CoreComponents/AppComponents 视图）。

## 证据
见 `bluewhale.architecture-understanding.md`。