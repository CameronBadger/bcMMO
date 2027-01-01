# Stages the built Quartz site for hosting under a sub-path that serves exact
# paths only (the artifact host): every internal link gets an explicit .html,
# and a small runtime shim fixes links the page builds in the browser.
import io, json, os, re, shutil, sys

SRC = r'C:/Users/cameronbadger/AppData/Local/Temp/claude/s/257763969818/scratchpad/quartz/public'
DST = r'C:/Users/cameronbadger/AppData/Local/Temp/claude/s/257763969818/scratchpad/site'

SKIP = re.compile(r'^(https?:|mailto:|tel:|javascript:|data:|#)', re.I)
HAS_EXT = re.compile(r'\.[A-Za-z0-9]{2,5}$')

def fix_link(h):
    if not h or SKIP.match(h):
        return h
    frag = ''
    if '#' in h:
        h, frag = h.split('#', 1)
        frag = '#' + frag
    if not h:
        return frag
    if h.endswith('/'):
        return h + 'index.html' + frag
    last = h.rsplit('/', 1)[-1]
    if last in ('.', '..'):
        return h + '/index.html' + frag
    if HAS_EXT.search(last):
        return h + frag
    return h + '.html' + frag

SHIM = """<script>
/* Preview shim for a host that serves exact paths only.
   Two jobs: give every link an explicit .html, and turn links the page
   builds at runtime into absolute paths under this copy's own root, so
   they keep working after an in-page navigation. */
(function () {
  var depth = %DEPTH%;
  var parts = location.pathname.split("/");
  parts.pop();                       /* drop the file name */
  for (var i = 0; i < depth; i++) parts.pop();
  var base = parts.join("/") + "/";  /* e.g. "/" or "/wiki/" */
  var skip = /^(https?:|mailto:|tel:|javascript:|data:|#)/i;
  var hasExt = /\\.[A-Za-z0-9]{2,5}$/;
  function fix(a) {
    var h = a.getAttribute("href");
    if (!h || skip.test(h)) return;
    var frag = "";
    if (h.indexOf("#") > -1) { frag = h.slice(h.indexOf("#")); h = h.slice(0, h.indexOf("#")); }
    var root = h.charAt(0) === "/";
    if (!h) { if (frag) a.setAttribute("href", frag); return; }
    if (h.charAt(h.length - 1) === "/") h += "index.html";
    else {
      var last = h.split("/").pop();
      if (last === "." || last === "..") h += "/index.html";
      else if (!hasExt.test(last)) h += ".html";
      else if (!root) return;        /* a plain relative link is already right */
    }
    if (root && h.slice(0, base.length) !== base) h = base + h.slice(1);
    a.setAttribute("href", h + frag);
  }
  function sweep() {
    var as = document.getElementsByTagName("a");
    for (var i = 0; i < as.length; i++) fix(as[i]);
  }
  sweep();
  document.addEventListener("DOMContentLoaded", sweep);
  new MutationObserver(sweep).observe(document.documentElement, { childList: true, subtree: true });
})();
</script>"""
def main():
    if os.path.isdir(DST):
        shutil.rmtree(DST)
    shutil.copytree(SRC, DST)

    pages = 0
    for root, _dirs, files in os.walk(DST):
        for name in files:
            if not name.endswith('.html'):
                continue
            path = os.path.join(root, name)
            depth = os.path.relpath(path, DST).replace('\\', '/').count('/')
            s = io.open(path, encoding='utf-8').read()
            s = re.sub(r'href="([^"]*)"', lambda m: 'href="%s"' % fix_link(m.group(1)), s)
            shim = SHIM.replace('%DEPTH%', str(depth))
            if '</body>' in s:
                s = s.replace('</body>', shim + '</body>', 1)
            else:
                s += shim
            io.open(path, 'w', encoding='utf-8', newline='').write(s)
            pages += 1

    ci = os.path.join(DST, 'static', 'contentIndex.json')
    if os.path.isfile(ci):
        d = json.load(io.open(ci, encoding='utf-8'))
        out = {}
        for slug, v in d.items():
            out[slug if slug.endswith('.html') else slug + '.html'] = v
        json.dump(out, io.open(ci, 'w', encoding='utf-8', newline=''), ensure_ascii=False)

    print('staged pages:', pages)
    print('files:', sum(len(f) for _r, _d, f in os.walk(DST)))

main()
