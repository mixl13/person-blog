"""截取博客 6 个页面截图：禁用动画、独立目录、h1 元素截图交叉校验。"""
import os
import shutil
from playwright.sync_api import sync_playwright

BASE = 'http://localhost:5173'
TESTS_DIR = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(TESTS_DIR, 'shots_final')
if os.path.isdir(OUT):
    shutil.rmtree(OUT)
os.makedirs(OUT, exist_ok=True)

DISABLE_ANIM = """
*, *::before, *::after {
  animation: none !important;
  transition: none !important;
}
"""

PAGES = [
    ('home', '/'),
    ('articles', '/articles'),
    ('archive', '/archive'),
    ('tags', '/tags'),
    ('about', '/about'),
    ('workspace', '/workspace'),
]

with sync_playwright() as p:
    browser = p.chromium.launch(headless=True, channel='msedge')
    page = browser.new_page(viewport={'width': 1440, 'height': 900})
    for name, path in PAGES:
        page.goto(BASE + path, wait_until='networkidle')
        page.add_style_tag(content=DISABLE_ANIM)
        page.wait_for_timeout(800)
        h1 = page.locator('h1').first.inner_text()
        # 整页截图
        page.screenshot(path=os.path.join(OUT, f'{name}.png'), full_page=True)
        # h1 元素截图（交叉校验用）
        page.locator('h1').first.screenshot(path=os.path.join(OUT, f'{name}-h1.png'))
        print(f'{name}: h1={h1!r} | url={page.url}')
    browser.close()
print(f'done -> {OUT}')
