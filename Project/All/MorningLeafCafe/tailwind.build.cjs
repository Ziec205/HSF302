/* Builds src/main/resources/static/css/tailwind.css with the same design tokens as the CDN (static/js/tailwind.config.js).
   Run in this folder (commands in README):
     npm install --no-save --no-package-lock tailwindcss@3.4.17 @tailwindcss/forms @tailwindcss/container-queries
     npx tailwindcss -c tailwind.build.cjs -o src/main/resources/static/css/tailwind.css --minify */
const fs = require('fs');
const path = require('path');
const tailwind = {};
new Function('tailwind', fs.readFileSync(path.join(__dirname, 'src/main/resources/static/js/tailwind.config.js'), 'utf8'))(tailwind);

module.exports = {
    ...tailwind.config,
    content: ['templates/**/*.html', 'static/js/*.js'].map(p => path.join(__dirname, 'src/main/resources', p).replace(/\\/g, '/')),
    plugins: [require('@tailwindcss/forms'), require('@tailwindcss/container-queries')]
};
