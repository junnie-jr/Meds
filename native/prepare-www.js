// Copies the web app into www/ so Capacitor can bundle it.
const fs = require("fs");
fs.rmSync("www", { recursive: true, force: true });
fs.mkdirSync("www/icons", { recursive: true });
for (const f of ["index.html", "manifest.webmanifest", "cat_alert.mp3"]) fs.copyFileSync(f, "www/" + f);
for (const f of fs.readdirSync("icons")) fs.copyFileSync("icons/" + f, "www/icons/" + f);
console.log("www/ ready");
