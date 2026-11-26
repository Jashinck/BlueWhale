import base64
import re
from pathlib import Path

import markdown

ROOT = Path("/Users/artisan/Library/Mobile Documents/com~apple~CloudDocs/Documents/Agent/Framework/BlueWhale")
md_text = (ROOT / "blog-bluewhale.md").read_text(encoding="utf-8")
body = markdown.markdown(md_text, extensions=["fenced_code", "tables"])

count = 0
def inline_img(m):
    global count
    rel = m.group(1)
    data = (ROOT / rel).read_bytes()
    count += 1
    return 'src="data:image/png;base64,' + base64.b64encode(data).decode() + '"'

body = re.sub(r'src="(doc/blog/[^"]+\.png)"', inline_img, body)
count = len(re.findall(r'src="data:image/png;base64,', body))
title = md_text.splitlines()[0].lstrip("# ").strip()

html = f"""<!doctype html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{title}</title>
<style>
  body {{ margin: 0; background: #ffffff; color: #111827;
         font-family: -apple-system, 'Helvetica Neue', Helvetica, Arial, 'PingFang SC', 'Microsoft YaHei', sans-serif; }}
  article {{ max-width: 880px; margin: 0 auto; padding: 48px 24px 80px; line-height: 1.85; font-size: 16px; }}
  h1 {{ font-size: 28px; line-height: 1.4; margin: 0 0 24px; }}
  h2 {{ font-size: 21px; margin: 44px 0 16px; padding-left: 12px; border-left: 4px solid #2563eb; }}
  p {{ margin: 14px 0; }}
  img {{ max-width: 100%; height: auto; display: block; margin: 20px auto;
         border: 1px solid #e5e7eb; border-radius: 8px; }}
  blockquote {{ margin: 16px 0; padding: 10px 16px; background: #f9fafb;
                border-left: 4px solid #d1d5db; color: #4b5563; }}
  blockquote p {{ margin: 6px 0; }}
  pre {{ background: #f6f8fa; border: 1px solid #e5e7eb; border-radius: 8px;
         padding: 14px 16px; overflow-x: auto; font-size: 13px; line-height: 1.6; }}
  code {{ font-family: 'SF Mono', Menlo, Consolas, monospace; font-size: 0.9em; }}
  p code, li code {{ background: #f3f4f6; border-radius: 4px; padding: 2px 5px; }}
  ul, ol {{ padding-left: 26px; }}
  li {{ margin: 6px 0; }}
  a {{ color: #2563eb; text-decoration: none; }}
  strong {{ color: #0f172a; }}
</style>
</head>
<body>
<article>
{body}
</article>
</body>
</html>
"""
out = ROOT / "blog-bluewhale.html"
out.write_text(html, encoding="utf-8")
print("images inlined:", count, "bytes:", out.stat().st_size)