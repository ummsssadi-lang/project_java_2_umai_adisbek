#!/bin/bash
# Builds docs/user-guide/DebtTracker-User-Guide.pdf from user-guide.md.
# Needs pandoc and Node.js with Playwright (Chromium).
set -e
cd "$(dirname "$0")"
pandoc user-guide.md -s --toc --toc-depth=1 -c style.css \
  -o user-guide.html
node -e "
const { chromium } = require('playwright');
(async () => {
  const b = await chromium.launch();
  const p = await b.newPage();
  await p.goto('file://' + process.cwd() + '/user-guide.html', { waitUntil: 'networkidle' });
  await p.pdf({ path: 'DebtTracker-User-Guide.pdf', format: 'A4',
    margin: { top: '18mm', bottom: '18mm', left: '16mm', right: '16mm' },
    displayHeaderFooter: true, headerTemplate: '<span></span>',
    footerTemplate: '<div style=\"font-size:8px;width:100%;text-align:center;color:#888\">DebtTracker · <span class=pageNumber></span> / <span class=totalPages></span></div>' });
  await b.close();
})();"
rm user-guide.html
echo "Done: DebtTracker-User-Guide.pdf"
