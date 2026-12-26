import {defineConfig} from 'vite';
import react from '@vitejs/plugin-react';
import {readFileSync} from 'node:fs';
import {createHash} from 'node:crypto';

export default defineConfig({
  test: {setupFiles:["./src/testSetup.js"]},
  plugins: [react(), {
    name: 'offline-shell',
    apply: 'build',
    generateBundle(_, bundle) {
            const assets = Object.keys(bundle).filter(name => /[.](js|css|woff2?|svg|png|webp)$/.test(name));
      const version = createHash('sha256').update(assets.join('|')).digest('hex').slice(0, 16);
      const template = readFileSync(new URL('./offline-worker.template.js', import.meta.url), 'utf8');
      this.emitFile({type:'asset',fileName:'sw.js',source:template
        .replace('__VERSION__', version)
        .replace('__ASSETS__', JSON.stringify(['/', '/livestock-landscape.svg', ...assets.map(x=>'/'+x)]))});
    }
  }]
});
