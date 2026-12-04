const { chromium } = require('playwright');
const { PNG } = require('pngjs');
const assert = require('node:assert/strict');
const path = require('node:path');
const fs = require('node:fs');

async function pixelInfo(locator) {
    const buffer = await locator.screenshot();
    const png = PNG.sync.read(buffer);
    const colors = new Set();
    let darkPixels = 0;
    for (let i = 0; i < png.data.length; i += 16) {
        const [r, g, b] = png.data.subarray(i, i + 3);
        colors.add(`${r >> 4},${g >> 4},${b >> 4}`);
        if (r < 150 && g < 170 && b < 180) darkPixels++;
    }
    return { buffer, colors: colors.size, darkPixels };
}

(async () => {
    if (!process.env.TEST_PASSWORD) throw new Error('Set TEST_PASSWORD for the test account.');
    fs.mkdirSync('logs', { recursive: true });
    const browser = await chromium.launch({
        headless: true,
        executablePath: process.env.BROWSER_PATH || 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe',
        args: ['--no-proxy-server', '--enable-unsafe-swiftshader']
    });
    try {
        const context = await browser.newContext({ viewport: { width: 1440, height: 1000 }, deviceScaleFactor: 1 });
        const page = await context.newPage();
        const errors = [];
        page.on('pageerror', error => { errors.push(error.message); console.log('Page error:', error.message); });
        page.on('console', message => { if (message.type() === 'error') console.log('Browser:', message.text().slice(0, 500)); });
        const baseUrl = process.env.BASE_URL || 'http://127.0.0.1:9636/';
        await page.goto(baseUrl + '#/login');
        await page.getByPlaceholder('请输入用户名').first().fill(process.env.TEST_USERNAME || 'admin');
        await page.getByPlaceholder('请输入密码').fill(process.env.TEST_PASSWORD);
        await page.getByRole('button', { name: '登录', exact: true }).click();
        await page.waitForURL('**/#/workbench');
        await page.goto(baseUrl + '#/device-status');
        await page.locator('.dt-scene canvas').waitFor({ timeout: 30000 });
        await page.waitForFunction(() => document.querySelector('.dt-device-title h2').textContent.includes('离心泵'));
        await page.waitForTimeout(1800);
        await page.screenshot({ path: 'logs/twin-desktop.png', fullPage: true });
        console.log('Desktop:', (await page.locator('.dt-main').innerText()).slice(0, 1300));
        const canvas = page.locator('.dt-scene canvas');
        const initial = await pixelInfo(canvas);
        assert(initial.colors > 60 && initial.darkPixels > 1500, 'Model must render visible geometry');
        await page.locator('.dt-part-row').filter({ hasText: '安装底座' }).click();
        await page.waitForFunction(() => document.querySelector('.dt-part-title').textContent.includes('安装底座'));
        const box = await canvas.boundingBox();
        await canvas.click({ position: { x: box.width * 0.5, y: box.height * 0.53 } });
        await page.waitForFunction(() => !document.querySelector('.dt-part-title').textContent.includes('安装底座'));
        await page.getByRole('button', { name: '自动环绕视角', exact: true }).click();
        await page.waitForTimeout(700);
        const moving = await pixelInfo(canvas);
        assert(!moving.buffer.equals(initial.buffer), 'Camera animation must change pixels');
        await page.getByRole('button', { name: '自动环绕视角', exact: true }).click();
        await page.locator('.dt-part-row').filter({ hasText: '驱动电机' }).click();
        await page.waitForFunction(() => document.querySelector('.dt-part-title').textContent.includes('驱动电机'));
        assert.match(await page.locator('.dt-part-title').innerText(), /驱动电机/);
        await page.getByLabel('透明外壳', { exact: true }).check();
        await page.getByLabel('拆解程度').fill('65');
        await page.getByLabel('拆解程度').dispatchEvent('input');
        await page.waitForTimeout(250);
        await page.screenshot({ path: 'logs/twin-exploded.png', fullPage: true });
        await page.getByLabel('隔离部件', { exact: true }).check();
        assert((await pixelInfo(canvas)).darkPixels > 100, 'Isolated part remains visible');
        await page.getByRole('button', { name: '复位视角', exact: true }).click();
        const history = page.getByRole('button', { name: '历史', exact: true });
        if (await history.isEnabled()) {
            await history.click();
            await page.getByLabel('历史采集时间').fill('0');
            await page.getByLabel('历史采集时间').dispatchEvent('input');
            assert.match(await page.locator('.dt-live-status').innerText(), /历史/);
            await page.getByRole('button', { name: '实时', exact: true }).click();
        }
        const deviceRows = page.locator('.dt-device-row');
        if (await deviceRows.count() > 1) {
            await deviceRows.nth(1).click();
            await page.waitForTimeout(1000);
            assert.match(await page.locator('.dt-device-title').innerText(), /DEV017/);
        }
        await page.setViewportSize({ width: 390, height: 844 });
        await page.waitForTimeout(1000);
        await page.getByLabel('选择部件', { exact: true }).selectOption('pump');
        await page.screenshot({ path: 'logs/twin-mobile.png', fullPage: true });
        assert((await pixelInfo(canvas)).darkPixels > 500, 'Mobile model is visible');
        const overflow = await page.evaluate(() => document.documentElement.scrollWidth > innerWidth + 1);
        assert.equal(overflow, false, 'Mobile must not overflow horizontally');
        await page.getByRole('link', { name: '列表监控' }).click();
        await page.waitForURL('**/#/device-status-list');
        await page.goto(baseUrl + '#/device-status');
        await page.locator('.dt-scene canvas').waitFor();
        assert.equal(await page.locator('.dt-scene canvas').count(), 1, 'Remount creates only one canvas');
        assert.deepEqual(errors, [], 'No browser runtime errors');
        console.log(JSON.stringify({ passed: true, uniqueCanvasColors: initial.colors, modelPixels: initial.darkPixels, screenshots: ['twin-desktop.png', 'twin-exploded.png', 'twin-mobile.png'] }));
    } finally { await browser.close(); }
})().catch(error => { console.error(error); process.exitCode = 1; });
