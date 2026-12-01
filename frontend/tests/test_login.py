"""登录功能前后端联调测试（Playwright + 本地 Edge）。"""
import os
from playwright.sync_api import sync_playwright

BASE = "http://localhost:5176"  # 本次 Vite 实际端口
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "screenshots")
os.makedirs(OUT, exist_ok=True)

passed = []
failed = []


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

    # 收集接口错误
    api_errors = []
    page.on("response", lambda r: api_errors.append(r.url) if "/api/auth/login" in r.url and r.status >= 500 else None)

    # ---------- 1. 未登录访问首页，显示「登录」入口 ----------
    print("\n[1] 未登录状态")
    page.goto(BASE + "/", wait_until="networkidle")
    page.wait_for_timeout(600)
    login_btn = page.locator("button[title='登录']")
    check("首页显示登录入口", login_btn.count() > 0)
    page.screenshot(path=os.path.join(OUT, "login-1-anonymous.png"), full_page=False)

    # ---------- 2. 点击进入登录页 ----------
    print("[2] 进入登录页")
    login_btn.first.click()
    page.wait_for_url("**/login", timeout=5000)
    page.wait_for_timeout(600)
    check("跳转到 /login", "/login" in page.url)
    check("页面标题「欢迎回来」", page.locator("h1", has_text="欢迎回来").count() > 0)
    check("无注册入口", page.locator("text=注册").count() == 0 or page.locator("text=暂未开放").count() > 0)
    page.screenshot(path=os.path.join(OUT, "login-2-form.png"), full_page=False)

    # ---------- 3. 空表单校验 ----------
    print("[3] 空表单校验")
    page.locator("button[type=submit]").click()
    page.wait_for_timeout(300)
    check("空用户名提示", page.locator("text=请输入用户名").count() > 0)

    # ---------- 4. 错误密码 ----------
    print("[4] 错误密码")
    page.fill("input[autocomplete=username]", "admin")
    page.fill("input[autocomplete=current-password]", "wrong-pass")
    page.locator("button[type=submit]").click()
    page.wait_for_timeout(1500)
    check("显示后端错误「账号或密码错误」", page.locator("text=账号或密码错误").count() > 0)
    check("错误后仍停留在登录页", "/login" in page.url)
    page.screenshot(path=os.path.join(OUT, "login-3-error.png"), full_page=False)

    # ---------- 5. 正确登录 ----------
    print("[5] 正确登录 admin/123456")
    page.fill("input[autocomplete=current-password]", "123456")
    page.locator("button[type=submit]").click()
    page.wait_for_url(lambda u: "/login" not in u, timeout=8000)
    page.wait_for_timeout(800)
    check("登录后跳转离开 /login", "/login" not in page.url)

    token = page.evaluate("localStorage.getItem('blog_token')")
    check("localStorage 持久化 token", bool(token) and len(token) > 20)

    nav_user = page.locator("header").get_by_text("Mixl", exact=False)
    check("导航栏显示昵称 Mixl", nav_user.count() > 0)
    page.screenshot(path=os.path.join(OUT, "login-4-success.png"), full_page=False)

    # ---------- 6. 刷新保持登录态 ----------
    print("[6] 刷新保持登录态")
    page.reload(wait_until="networkidle")
    page.wait_for_timeout(600)
    check("刷新后仍有昵称", page.locator("header").get_by_text("Mixl", exact=False).count() > 0)

    # ---------- 7. 调用受保护接口（带 token） ----------
    print("[7] 受保护接口")
    me = page.evaluate(
        """async () => {
            const t = localStorage.getItem('blog_token');
            const r = await fetch('/api/auth/me', { headers: { Authorization: 'Bearer ' + t } });
            return await r.json();
        }"""
    )
    check("/api/auth/me 返回 200", me.get("code") == 200, str(me))
    check("me 数据为 admin", (me.get("data") or {}).get("username") == "admin")

    # ---------- 8. 退出登录 ----------
    print("[8] 退出登录")
    page.locator("header button").filter(has_text="Mixl").first.click()
    page.wait_for_timeout(300)
    page.locator("text=退出登录").click()
    page.wait_for_url("**/login", timeout=5000)
    check("退出后跳转登录页", "/login" in page.url)
    token_after = page.evaluate("localStorage.getItem('blog_token')")
    check("退出后 token 已清除", token_after is None)
    page.screenshot(path=os.path.join(OUT, "login-5-logout.png"), full_page=False)

    # ---------- 9. 未登录访问受保护接口 → 401 ----------
    print("[9] 未登录访问受保护接口")
    unauth = page.evaluate(
        """async () => {
            const r = await fetch('/api/agent/sessions');
            return { status: r.status, body: await r.json() };
        }"""
    )
    check("无 token 返回 401", unauth["status"] == 401, str(unauth))

    browser.close()

print("\n========== 结果 ==========")
print(f"通过 {len(passed)} 项 / 失败 {len(failed)} 项")
for f in failed:
    print(f"  ✗ {f}")
if api_errors:
    print(f"服务端 5xx: {api_errors}")
raise SystemExit(1 if failed else 0)
