import {playwright} from '@vitest/browser-playwright';
import {defineConfig} from 'vitest/config';

export default defineConfig({
  test: {
    restoreMocks: true,
    browser: {
      enabled: true,
      headless: true,
      // Exercise desktop navigation and the compact layout checks (651–1200px).
      viewport: {width: 1024, height: 768},
      provider: playwright({
        launchOptions: {
          channel: 'chrome',
          // Keep real history updates in the rapid navigation tests.
          args: ['--disable-ipc-flooding-protection']
        }
      }),
      instances: [{browser: 'chromium'}]
    }
  }
});
