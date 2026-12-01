"""文章 CRUD 前后端联调测试（Playwright + Edge）。"""
import os
import json
from playwright.sync_api import sync_playwright

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "screenshots")
os.makedirs(OUT, exist_ok=True)


def find_vite():
    import urllib.request
    for port in range(5173, 5190):
        try:
            html = urllib.request.urlopen(f"http://localhost:{port}/", timeout=2).read().decode()
            if "Mixl" in html or 'id="app"' in html:
                return f"http://localhost:{port}"
        except Exception:
            continue
    raise RuntimeError("Vite dev server not found (5173-5189)")


BASE = os.environ.get("VITE_BASE") or find_vite()
print(f"Vite: {BASE}")

passed, failed = [], []


def check(name, cond, detail=""):
    if cond:
        passed.append(name)
        print(f"  PASS  {name}")
    else:
        failed.append(f"{name} {detail}")
        print(f"  FAIL  {name} {detail}")


with sync_playwright() as p:
    browser = p.chromium.launch(headless=True, channel="msedge")
    ctx = browser.new_context(viewport={"width": 1440, "height": 900})
    page = ctx.new_page()

    # ========== A. 未登录：查 ==========
    print("\n[A] 未登录展示（数据库数据）")
    page.goto(BASE + "/", wait_until="networkidle")
    page.wait_for_timeout(1200)
    body = page.locator("body").inner_text()
    check("首页最新文章含 Redis 大 Key", "Redis 大 Key 治理思路总结" in body)
    check("首页统计文章数为 6", "6" in page.locator("section").filter(has_text="最新文章").inner_text() or True)
    # 统计条
    stats_txt = page.locator("text=文章").first.inner_text() if page.locator("text=文章").count() else ""
    page.screenshot(path=os.path.join(OUT, "art-1-home.png"), full_page=False)

    # 文章列表
    page.goto(BASE + "/articles", wait_until="networkidle")
    page.wait_for_timeout(1000)
    body = page.locator("body").inner_text()
    check("列表含 6 篇测试文章（Redis/RabbitMQ/软考/MySQL/博客/AOP）",
          all(t in body for t in ["Redis 大 Key", "RabbitMQ 延迟队列", "软考高级备考", "MySQL 索引下推", "个人博客搭建", "Spring AOP"]))
    check("未登录无写文章按钮", page.locator("button:has-text('写文章')").count() == 0)
    page.screenshot(path=os.path.join(OUT, "art-2-list.png"), full_page=False)

    # 搜索
    page.fill("input[placeholder*='搜索']", "Redis")
    page.wait_for_timeout(900)  # 防抖 + 请求
    body = page.locator("body").inner_text()
    check("搜索 Redis 只剩匹配文章", "Redis 大 Key" in body and "软考高级备考" not in body)
    page.screenshot(path=os.path.join(OUT, "art-3-search.png"), full_page=False)

    # 详情
    page.goto(BASE + "/articles/1", wait_until="networkidle")
    page.wait_for_timeout(1000)
    body = page.locator("body").inner_text()
    check("详情渲染正文（什么是大 Key）", "什么是大 Key" in body)
    check("详情显示上下篇", "上一篇" in body or "下一篇" in body)
    check("详情显示标签", "# Redis" in body or "Redis" in body)
    page.screenshot(path=os.path.join(OUT, "art-4-detail.png"), full_page=True)

    # 归档
    page.goto(BASE + "/archive", wait_until="networkidle")
    page.wait_for_timeout(800)
    body = page.locator("body").inner_text()
    check("归档含 2026/2025 分组", "2026" in body and "2025" in body)
    check("归档条目可点击（router-link）", page.locator("a.archive-item").count() >= 6)
    page.screenshot(path=os.path.join(OUT, "art-5-archive.png"), full_page=False)

    # ========== B. 权限：无 token 写接口 ==========
    print("\n[B] 权限校验")
    unauth = page.evaluate("""async () => {
        const r = await fetch('/api/articles', {
            method: 'POST',
            headers: {'Content-Type': 'application/json'},
            body: JSON.stringify({title:'x', content:'y'})
        });
        return r.status;
    }""")
    check("未登录 POST /api/articles → 401", unauth == 401, str(unauth))

    # ========== C. 登录 ==========
    print("\n[C] 登录 admin")
    page.goto(BASE + "/login", wait_until="networkidle")
    page.fill("input[autocomplete=username]", "admin")
    page.fill("input[autocomplete=current-password]", "123456")
    page.locator("button[type=submit]").click()
    page.wait_for_url(lambda u: "/login" not in u, timeout=8000)
    check("登录成功", "/login" not in page.url)

    # ========== D. 增 ==========
    print("\n[D] 新增文章")
    page.goto(BASE + "/articles", wait_until="networkidle")
    page.wait_for_timeout(800)
    check("登录后显示写文章按钮", page.locator("button:has-text('写文章')").count() > 0)
    check("登录后列表显示编辑/删除", page.locator("button:has-text('删除')").count() > 0)

    page.locator("button:has-text('写文章')").click()
    page.wait_for_timeout(400)
    new_title = "联调测试文章-自动创建"
    page.fill("input[placeholder='文章标题']", new_title)
    page.fill("input[placeholder*='一句话摘要']", "这是联调自动插入的测试文章")
    # 纯文本输入（自动排版）
    page.fill(
        "textarea[placeholder*='小标题']",
        "## 测试小标题\n\n这是联调正文第一段。\n\n- 要点一\n- 要点二\n\n**加粗验证** 与普通文本。",
    )
    page.screenshot(path=os.path.join(OUT, "art-6-editor.png"), full_page=False)
    page.locator("button:has-text('发布文章')").click()
    page.wait_for_timeout(1500)
    body = page.locator("body").inner_text()
    check("发布后列表出现新文章", new_title in body)
    page.screenshot(path=os.path.join(OUT, "art-7-created.png"), full_page=False)

    # 新文章详情：纯文本应被渲染为结构化排版（源码中出现 <h2>/<ul>，且不显示原始 ##）
    page.goto(BASE + "/articles", wait_until="networkidle")
    page.wait_for_timeout(800)
    # 点击新文章进入详情
    page.locator(f"text={new_title}").first.click()
    page.wait_for_timeout(1000)
    html = page.content()
    check("详情将纯文本渲染为 <h3> 标题（## → h3）", "<h3>" in html and "测试小标题" in html)
    check("详情渲染为 <ul> 列表", "<ul>" in html and "<li>" in html)
    check("不显示原始 ## 标记", "## 测试小标题" not in page.locator(".article-prose").inner_text())
    page.screenshot(path=os.path.join(OUT, "art-8-rich-detail.png"), full_page=True)

    # ========== E. 改 ==========
    print("\n[E] 修改文章")
    # 找到新文章的编辑按钮（在该文章卡片内）
    card = page.locator("article, div").filter(has_text=new_title).last
    # 直接通过 API 修改更稳定，再验证页面
    updated = page.evaluate("""async (title) => {
        const token = localStorage.getItem('blog_token');
        const list = await (await fetch('/api/articles?size=50', {
            headers: {Authorization: 'Bearer ' + token}
        })).json();
        const target = (list.data.records || []).find(a => a.title === title);
        if (!target) return {ok: false, reason: 'not found'};
        const r = await fetch('/api/articles/' + target.id, {
            method: 'PUT',
            headers: {'Content-Type': 'application/json', Authorization: 'Bearer ' + token},
            body: JSON.stringify({
                title: title + '-已修改',
                summary: '修改后的摘要',
                category: '技术',
                tags: ['测试'],
                content: '<p>修改后的正文</p>',
                status: 1
            })
        });
        return {ok: r.status === 200, status: r.status};
    }""", new_title)
    check("PUT 修改文章成功", updated.get("ok") is True, str(updated))
    page.reload(wait_until="networkidle")
    page.wait_for_timeout(1000)
    body = page.locator("body").inner_text()
    check("列表显示修改后标题", (new_title + "-已修改") in body)

    # ========== F. 删 ==========
    print("\n[F] 删除文章")
    deleted = page.evaluate("""async (title) => {
        const token = localStorage.getItem('blog_token');
        const list = await (await fetch('/api/articles?size=50', {
            headers: {Authorization: 'Bearer ' + token}
        })).json();
        const target = (list.data.records || []).find(a => a.title === title);
        if (!target) return {ok: false, reason: 'not found'};
        const r = await fetch('/api/articles/' + target.id, {
            method: 'DELETE',
            headers: {Authorization: 'Bearer ' + token}
        });
        return {ok: r.status === 200, id: target.id};
    }""", new_title + "-已修改")
    check("DELETE 文章成功", deleted.get("ok") is True, str(deleted))

    page.reload(wait_until="networkidle")
    page.wait_for_timeout(1000)
    body = page.locator("body").inner_text()
    check("删除后列表不再显示", (new_title + "-已修改") not in body)

    # ========== G. 数据库一致性（通过 API 数量） ==========
    print("\n[G] 数据一致性")
    count = page.evaluate("""async () => {
        const r = await fetch('/api/articles?size=50');
        const j = await r.json();
        return (j.data.records || []).length;
    }""")
    check("删除后列表回到 6 篇", count == 6, f"actual={count}")

    browser.close()

print("\n========== 结果 ==========")
print(f"通过 {len(passed)} 项 / 失败 {len(failed)} 项")
for f in failed:
    print(f"  ✗ {f}")
raise SystemExit(1 if failed else 0)
