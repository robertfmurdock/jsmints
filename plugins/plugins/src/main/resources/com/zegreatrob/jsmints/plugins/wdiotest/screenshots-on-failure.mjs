import {randomUUID} from 'node:crypto'
import {mkdir} from 'node:fs/promises'
import path from 'path'

export function configure(config, directories) {
    const previousAfterTest = config.afterTest
    config.afterTest = async function (test, context, result) {
        if (previousAfterTest) {
            await previousAfterTest.apply(this, arguments)
        }
        if (result.passed) {
            return;
        }
        const screenshotDir = path.join(directories.reports, 'html/screenshots');
        await mkdir(screenshotDir, {recursive: true});
        const filepath = path.join(screenshotDir, randomUUID() + '.png');
        await browser.saveScreenshot(filepath);
        process.emit('test:screenshot', filepath);
    }

    return config
}
