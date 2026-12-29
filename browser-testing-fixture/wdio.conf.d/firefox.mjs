import { existsSync } from 'node:fs'
import { join } from 'node:path'

export function configure(config, directories) {
    // GitHub's Ubuntu image provides the driver directory. Skip WDIO's latest-version lookup.
    const driver = process.env.GECKOWEBDRIVER && join(process.env.GECKOWEBDRIVER, 'geckodriver')
    const headless = @HEADLESS@;
    let firefoxArgs = [];
    if(headless) {
        firefoxArgs.push('-headless')
    }
    config.capabilities.push(
        {
            browserName: 'firefox',
            acceptInsecureCerts: true,
            maxInstances: 1,
            'wdio:geckodriverOptions': driver && existsSync(driver) ? { binary: driver } : {},
            'moz:firefoxOptions': {
                args: firefoxArgs,
                binary: process.env.FIREFOX_BINARY
            },
        },
    )
    return config
}
