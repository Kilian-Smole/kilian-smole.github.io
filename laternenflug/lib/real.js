/* Grafik-Baukasten für Erntefeld 3D und Laternenflug (three.js r128):
   Rauschen, Texturen mit Relief, Laub aus Blattkarten, verwitterte Oberflächen, Nachbearbeitung mit Lichtschein. */
window.REAL = (() => {
  const T = window.THREE;
  // Qualitätsstufe: Handys bekommen eine sparsame Fassung. #q=low oder #q=high erzwingt eine Stufe.
  const force = /q=(low|high)/.exec(location.hash);
  const phone = matchMedia('(pointer:coarse)').matches && !matchMedia('(any-pointer:fine)').matches;
  const LOW = force ? force[1] === 'low' : phone;
  let sd = 1234567; const rnd = () => (sd = (sd*16807) % 2147483647)/2147483647;

  // ---- Kachelbares Rauschen, Werte 0..1 ----
  function field(n, f0, oct, gain = .5, ridge = false){
    const out = new Float32Array(n*n); let amp = 1, f = f0;
    for (let o = 0; o < oct && f <= n; o++, f *= 2, amp *= gain){
      const lat = new Float32Array(f*f); for (let i = 0; i < lat.length; i++) lat[i] = rnd();
      for (let y = 0; y < n; y++){
        const gy = y/n*f, y0 = gy | 0, fy = gy - y0, sy = fy*fy*(3 - 2*fy), r0 = y0*f, r1 = ((y0 + 1) % f)*f;
        for (let x = 0; x < n; x++){
          const gx = x/n*f, x0 = gx | 0, fx = gx - x0, sx = fx*fx*(3 - 2*fx), x1 = (x0 + 1) % f;
          const a = lat[r0 + x0], b = lat[r0 + x1], c = lat[r1 + x0], d = lat[r1 + x1];
          let v = a + (b - a)*sx; v += (c + (d - c)*sx - v)*sy;
          out[y*n + x] += (ridge ? 1 - Math.abs(v*2 - 1) : v)*amp;
        }
      }
    }
    let lo = 1e9, hi = -1e9; for (const v of out){ if (v < lo) lo = v; if (v > hi) hi = v; }
    for (let i = 0; i < out.length; i++) out[i] = (out[i] - lo)/(hi - lo);
    return out;
  }
  function dataTex(data, w, h, srgb, repeat){
    const t = new T.DataTexture(data, w, h, T.RGBAFormat);
    if (srgb) t.encoding = T.sRGBEncoding;
    t.wrapS = t.wrapT = repeat ? T.RepeatWrapping : T.ClampToEdgeWrapping;
    t.magFilter = T.LinearFilter; t.minFilter = T.LinearMipmapLinearFilter; t.generateMipmaps = true; t.anisotropy = LOW ? 2 : 12; t.needsUpdate = true; return t;
  }
  // fn(i, x, y) liefert [r, g, b, a?] in 0..255
  function pixTex(n, fn, srgb = true){
    const d = new Uint8ClampedArray(n*n*4);
    for (let y = 0, i = 0; y < n; y++) for (let x = 0; x < n; x++, i++){ const c = fn(i, x, y); d[i*4] = c[0]; d[i*4+1] = c[1]; d[i*4+2] = c[2]; d[i*4+3] = c.length > 3 ? c[3] : 255; }
    return dataTex(new Uint8Array(d.buffer), n, n, srgb, true);
  }
  function normalTex(h, n, k){
    return pixTex(n, (i, x, y) => {
      const dx = (h[y*n + (x + 1) % n] - h[y*n + (x + n - 1) % n])*k, dy = (h[((y + 1) % n)*n + x] - h[((y + n - 1) % n)*n + x])*k, l = 1/Math.hypot(dx, dy, 1);
      return [(-dx*l*.5 + .5)*255, (-dy*l*.5 + .5)*255, (l*.5 + .5)*255];
    }, false);
  }
  const mixc = (a, b, k) => [a[0] + (b[0] - a[0])*k, a[1] + (b[1] - a[1])*k, a[2] + (b[2] - a[2])*k];
  // Zeichnung auf Canvas -> Textur, deren durchsichtige Pixel die Umgebungsfarbe tragen (keine dunklen Ränder)
  function cutoutTex(w, h, fn, edge){
    const c = document.createElement('canvas'); c.width = w; c.height = h; const g = c.getContext('2d'); fn(g, w, h);
    const s = g.getImageData(0, 0, w, h).data, d = new Uint8Array(w*h*4);
    for (let y = 0; y < h; y++) for (let x = 0; x < w; x++){ const i = (y*w + x)*4, j = ((h - 1 - y)*w + x)*4, a = s[i+3], k = a/255;
      for (let q = 0; q < 3; q++) d[j+q] = a > 12 ? s[i+q]*k + edge[q]*(1 - k) : edge[q]; d[j+3] = a; }
    return dataTex(d, w, h, true, false);
  }
  const noiseN = 256, nA = field(noiseN, 4, 6), nB = field(noiseN, 8, 5), nC = field(noiseN, 4, 6, .55, true);
  const noise = pixTex(noiseN, i => [nA[i]*255, nB[i]*255, nC[i]*255], false);

  // ---- Laub ----
  function leafTex(hue = 95, sat = 38, lum = 27){
    return cutoutTex(256, 256, g => {
      for (let i = 0; i < 340; i++){
        const a = rnd()*6.283, r = Math.pow(rnd(), .62)*104, x = 128 + Math.cos(a)*r, y = 128 + Math.sin(a)*r, k = i/340;
        g.save(); g.translate(x, y); g.rotate(rnd()*6.283); const s = 7 + rnd()*7;
        g.fillStyle = `hsl(${hue + rnd()*22 - 11},${sat + rnd()*14 - 7}%,${lum - 11 + k*17 + rnd()*8}%)`;
        g.beginPath(); g.moveTo(-s, 0); g.quadraticCurveTo(0, -s*.75, s, 0); g.quadraticCurveTo(0, s*.75, -s, 0); g.fill();
        g.strokeStyle = 'rgba(225,240,170,.22)'; g.lineWidth = .8; g.beginPath(); g.moveTo(-s, 0); g.lineTo(s, 0); g.stroke(); g.restore();
      }
    }, [52, 74, 30]);
  }
  function needleTex(snow){
    return cutoutTex(256, 256, g => {
      const twig = (x, y, a, len, lw, dep) => {
        const ex = x + Math.cos(a)*len, ey = y + Math.sin(a)*len;
        g.strokeStyle = '#3b2c1e'; g.lineWidth = lw; g.beginPath(); g.moveTo(x, y); g.lineTo(ex, ey); g.stroke();
        for (let k = 0; k < len/1.5; k++){ const q = k*1.5/len, px = x + (ex - x)*q, py = y + (ey - y)*q; for (const s of [-1, 1]){
          const na = a + s*(.75 + rnd()*.35), nl = 9 + rnd()*7, l = 17 + rnd()*15; g.strokeStyle = snow && rnd() < .5 ? `hsl(205,25%,${72 + rnd()*22}%)` : `hsl(${128 + rnd()*22},${26 + rnd()*12}%,${l}%)`; g.lineWidth = 1.5;
          g.beginPath(); g.moveTo(px, py); g.lineTo(px + Math.cos(na)*nl, py + Math.sin(na)*nl); g.stroke(); } }
        if (dep) for (let q = .16; q < .95; q += .13) for (const s of [-1, 1]) twig(x + (ex - x)*q, y + (ey - y)*q, a + s*.85, len*.46*(1.08 - q), lw*.5, dep - 1);
      };
      twig(6, 128, 0, 232, 5, 1);
    }, snow ? [120, 138, 146] : [30, 48, 34]);
  }
  // Karten (Quads) zu einer Geometrie sammeln; Normalen zeigen vom Kronenzentrum weg, so wirkt die Krone rund
  function cards(){
    const pos = [], nor = [], uv = [], col = [];
    return {
      add(c, ux, vy, n, shade){ // Mitte, halbe Achsen, Normale, Helligkeit
        const P = [[-1,-1],[1,-1],[1,1],[-1,-1],[1,1],[-1,1]];
        for (const [a, b] of P){ pos.push(c.x + ux.x*a + vy.x*b, c.y + ux.y*a + vy.y*b, c.z + ux.z*a + vy.z*b); nor.push(n.x, n.y, n.z); uv.push(a*.5 + .5, b*.5 + .5); col.push(shade[0], shade[1], shade[2]); }
      },
      geo(){ const g = new T.BufferGeometry(); g.setAttribute('position', new T.Float32BufferAttribute(pos, 3)); g.setAttribute('normal', new T.Float32BufferAttribute(nor, 3)); g.setAttribute('uv', new T.Float32BufferAttribute(uv, 2)); g.setAttribute('color', new T.Float32BufferAttribute(col, 3)); return g; }
    };
  }
  const V = (x, y, z) => new T.Vector3(x, y, z);
  function blobCards(C, blobs, per, size, yLo, yHi){
    const all = V(0, 0, 0); blobs.forEach(b => all.add(b.c)); all.multiplyScalar(1/blobs.length);
    for (const b of blobs) for (let i = 0; i < per; i++){
      const u = rnd()*2 - 1, a = rnd()*6.283, s = Math.sqrt(1 - u*u), d = V(s*Math.cos(a), u, s*Math.sin(a)), r = .55 + .45*rnd();
      const c = V(b.c.x + d.x*b.r*r, b.c.y + d.y*b.r*r*.85, b.c.z + d.z*b.r*r);
      const q = new T.Quaternion().setFromEuler(new T.Euler(rnd()*6, rnd()*6, rnd()*6)), z = size*(.75 + rnd()*.5);
      const n = c.clone().sub(all).normalize().multiplyScalar(.65).add(d.multiplyScalar(.5)).add(V(0, .35, 0)).normalize();
      const hgt = Math.max(0, Math.min(1, (c.y - yLo)/(yHi - yLo))), k = (.42 + .58*r*r)*(.6 + .5*hgt);
      C.add(c, V(z, 0, 0).applyQuaternion(q), V(0, z, 0).applyQuaternion(q), n, [k*(.95 + rnd()*.12), k, k*.92]);
    }
  }
  function join(list){ // Geometrien ohne Index zusammenfügen (position, normal, uv)
    const out = { position:[], normal:[], uv:[] };
    for (const g0 of list){ const g = g0.index ? g0.toNonIndexed() : g0; for (const k in out){ const a = g.attributes[k], n = g.attributes.position.count*(k === 'uv' ? 2 : 3); if (a) for (let i = 0; i < n; i++) out[k].push(a.array[i]); else for (let i = 0; i < n; i++) out[k].push(0); } }
    const r = new T.BufferGeometry(); for (const k in out) r.setAttribute(k, new T.Float32BufferAttribute(out[k], k === 'uv' ? 2 : 3)); return r;
  }
  function limb(a, b, r0, r1, seg = 7){
    const d = b.clone().sub(a), g = new T.CylinderGeometry(r1, r0, d.length(), seg, 1, true); g.translate(0, d.length()/2, 0);
    g.applyMatrix4(new T.Matrix4().makeRotationFromQuaternion(new T.Quaternion().setFromUnitVectors(V(0, 1, 0), d.normalize()))); g.translate(a.x, a.y, a.z); return g;
  }
  // Laubbaum, etwa 8 m hoch; liefert { wood, leaves }
  function broadleaf(per){
    const wood = [limb(V(0, -.3, 0), V(.08, 1.6, .03), .42, .27, 9), limb(V(.08, 1.6, .03), V(-.05, 4.6, .1), .27, .13, 8)], blobs = [{ c:V(0, 5.9, 0), r:1.75 }], n = 6;
    for (let i = 0; i < n; i++){ const a = i/n*6.283 + rnd()*.6, r = 1.5 + rnd()*.7, y = 3.9 + rnd()*1.6, e = V(Math.cos(a)*r, y, Math.sin(a)*r); wood.push(limb(V(0, 1.9 + rnd()*1.2, .03), e, .13, .04, 5)); blobs.push({ c:e, r:1.25 + rnd()*.45 }); }
    const C = cards(); blobCards(C, blobs, per, .82, 2.8, 7.4); return { wood:join(wood), leaves:C.geo() };
  }
  function bush(per){ const C = cards(); blobCards(C, [{ c:V(0, .1, 0), r:.75 }, { c:V(.6, -.1, .2), r:.6 }, { c:V(-.55, -.12, -.2), r:.62 }], per, .48, -.7, .8); return C.geo(); }
  // Fichte, etwa 10 m hoch
  function spruce(tiers, arms){
    const C = cards();
    for (let t = 0; t < tiers; t++){ const q = t/(tiers - 1), y = 1 + q*8.4, len = 2.5*(1 - q)*(.9 + rnd()*.2) + .28;
      const m = Math.max(4, Math.round(arms*(1 - q*.5))); for (let k = 0; k < m; k++){ const a = k/m*6.283 + t*1.9 + rnd()*.35, droop = -.32 + q*.5 + rnd()*.12, ca = Math.cos(a), sa = Math.sin(a), hl = len/2;
        const dir = V(ca*Math.cos(droop), Math.sin(droop), sa*Math.cos(droop)), side = V(-sa, (rnd() - .5)*.5, ca).normalize(), sh = .7 + .4*q;
        // zwei gekreuzte Zweige je Ast, damit der Baum auch von der Seite dicht wirkt
        for (const roll of [-.62, .62]){ const c = dir.clone().multiplyScalar(hl*.94).add(V(0, y, 0)), s2 = side.clone().multiplyScalar(Math.cos(roll)).add(V(0, Math.sin(roll), 0)).normalize(), k2 = sh*(roll < 0 ? .8 : 1);
          C.add(c, dir.clone().multiplyScalar(hl), s2.multiplyScalar(hl*.5 + .22), V(ca*.75, .6, sa*.75).normalize(), [k2, k2, k2]); } } }
    return { wood:join([limb(V(0, -.3, 0), V(0, 9.6, 0), .22, .03, 6)]), leaves:C.geo() };
  }
  const backFix = sh => { sh.vertexShader = sh.vertexShader.replace('#include <lights_lambert_vertex>', '#include <lights_lambert_vertex>\n#ifdef DOUBLE_SIDED\n vLightBack = vLightFront;\n vIndirectBack = vIndirectFront;\n#endif'); };
  // Ausgeschnittene Blätter behalten auch in der Ferne ihre Dichte
  const COVER = '#include <map_fragment>\n { vec2 tx = vUv*256.0; vec2 ddx = dFdx(tx), ddy = dFdy(tx); float lod = max(0.0, 0.5*log2(max(dot(ddx, ddx), dot(ddy, ddy)))); diffuseColor.a *= 1.0 + lod*0.3; }';
  function leafMat(map, time, sway = 0){
    const m = new T.MeshLambertMaterial({ map, alphaTest:.42, side:T.DoubleSide, vertexColors:true });
    m.onBeforeCompile = sh => { backFix(sh); sh.uniforms.uTime = time; sh.uniforms.uSway = { value:sway };
      sh.fragmentShader = sh.fragmentShader.replace('#include <map_fragment>', COVER);
      sh.vertexShader = 'uniform float uTime, uSway;\n' + sh.vertexShader.replace('#include <begin_vertex>', `#include <begin_vertex>
        #ifdef USE_INSTANCING
        vec3 ip = instanceMatrix[3].xyz;
        #else
        vec3 ip = vec3(0.0);
        #endif
        transformed.x += uSway*(sin(uTime*1.1 + ip.x*.3 + position.y*.5)*.5 + sin(uTime*3.3 + position.x*2.1 + position.z*1.7)*.22)*max(position.y, 0.0)*.12;
        transformed.y += uSway*sin(uTime*2.7 + position.x*1.9 + ip.z)*.02;`); };
    m.extensions = { derivatives:true }; return m;
  }
  const leafDepth = map => new T.MeshDepthMaterial({ depthPacking:T.RGBADepthPacking, map, alphaTest:.42, side:T.DoubleSide });

  // ---- Verwitterte Oberflächen: Staub, Schlieren, matte Stellen ----
  function weather(m, amount, dust = [.34, .27, .17]){
    const U = { uNoise:{ value:noise }, uDirt:{ value:amount }, uDust:{ value:new T.Vector3(...dust) } };
    m.onBeforeCompile = sh => { Object.assign(sh.uniforms, U);
      sh.vertexShader = 'varying vec3 vLP; varying float vUpN;\n' + sh.vertexShader.replace('#include <begin_vertex>', '#include <begin_vertex>\n vLP = position; vUpN = normalize(mat3(modelMatrix)*normal).y;');
      sh.fragmentShader = 'uniform sampler2D uNoise; uniform float uDirt; uniform vec3 uDust; varying vec3 vLP; varying float vUpN; float gDirt;\n' + sh.fragmentShader
        .replace('#include <color_fragment>', `#include <color_fragment>
          float dn1 = texture2D(uNoise, vLP.xz*.21 + vLP.y*.17).r, dn2 = texture2D(uNoise, vLP.zy*.63 + vLP.x*.41).g, dn3 = texture2D(uNoise, vec2(vLP.x*2.3 + vLP.z*2.1, vLP.y*.35)).b;
          gDirt = clamp(smoothstep(.42, 1.0, dn1*.45 + dn2*.35 + dn3*.2 + max(vUpN, 0.0)*.08)*uDirt, 0.0, 1.0);
          diffuseColor.rgb = mix(diffuseColor.rgb*(.93 + .14*dn2), uDust, gDirt);`)
        .replace('#include <roughnessmap_fragment>', '#include <roughnessmap_fragment>\n roughnessFactor = mix(roughnessFactor, .96, gDirt);\n #ifdef CLEARCOAT\n #endif'); };
    return m;
  }
  // Reifen mit runder Flanke und Stollen, in einem Stück (Achse = Y)
  function tire(r, w, lugs){
    const h = w/2, pr = [[.56, .8], [.62, .98], [.8, 1.04], [.93, .97], [1, .78], [1.005, .3], [1.005, -.3], [1, -.78], [.93, -.97], [.8, -1.04], [.62, -.98], [.56, -.8]].map(([a, b]) => new T.Vector2(a*r, b*h)).reverse();
    const L = [new T.LatheGeometry(pr, 32)];
    for (let k = 0; k < lugs; k++) for (const s of [-1, 1]){ const a = (k + (s > 0 ? .5 : 0))/lugs*6.283, g = new T.BoxGeometry(r*.085, w*.5, r*.085); g.rotateX(0); g.rotateZ(0);
      g.applyMatrix4(new T.Matrix4().makeRotationX(s*.55)); g.translate(r*1.02, s*w*.24, 0); g.rotateY(a); L.push(g); }
    const g = join(L); return g;
  }
  // Alle Teile eines Modells je Material zu einem Netz verschmelzen (spart sehr viele Zeichenaufrufe)
  function bake(root, skip = new Set()){
    root.updateMatrixWorld(true); const inv = root.matrixWorld.clone().invert(), by = new Map(), m4 = new T.Matrix4(), im = new T.Matrix4();
    (function go(o){
      if (skip.has(o) || !o.visible) return;
      if (o.isMesh && !Array.isArray(o.material)){ if (!by.has(o.material)) by.set(o.material, []); const L = by.get(o.material); m4.multiplyMatrices(inv, o.matrixWorld);
        if (o.isInstancedMesh) for (let i = 0; i < o.count; i++){ o.getMatrixAt(i, im); im.premultiply(m4); L.push(o.geometry.clone().applyMatrix4(im)); } else L.push(o.geometry.clone().applyMatrix4(m4)); }
      o.children.forEach(go);
    })(root);
    const g = new T.Group(); for (const [mat, L] of by){ const m = new T.Mesh(join(L), mat); m.castShadow = !mat.transparent; m.receiveShadow = true; g.add(m); } return g;
  }
  // Modell einmal auf eine Textur fotografieren (für ferne Bäume)
  function impostor(renderer, obj, w, h, px = 256){
    const s = new T.Scene(), cam = new T.OrthographicCamera(-w/2, w/2, h, 0, .1, 60), rt = new T.WebGLRenderTarget(px, px, { encoding:T.sRGBEncoding });
    cam.position.set(0, 0, 25); s.add(obj, new T.HemisphereLight(0xffffff, 0x555555, 1.0)); const d = new T.DirectionalLight(0xffffff, .55); d.position.set(.5, 1, .6); s.add(d);
    const tm = renderer.toneMapping, cc = new T.Color(); renderer.getClearColor(cc); const ca = renderer.getClearAlpha(), sm = renderer.shadowMap.autoUpdate;
    renderer.toneMapping = T.NoToneMapping; renderer.setClearColor(0x000000, 0); renderer.setRenderTarget(rt); renderer.clear(); renderer.render(s, cam);
    const b = new Uint8Array(px*px*4); renderer.readRenderTargetPixels(rt, 0, 0, px, px, b); renderer.setRenderTarget(null); renderer.setClearColor(cc, ca); renderer.toneMapping = tm; rt.dispose();
    let R = 0, G = 0, B = 0, n = 1; for (let i = 0; i < b.length; i += 4) if (b[i+3] > 200){ R += b[i]; G += b[i+1]; B += b[i+2]; n++; }
    for (let i = 0; i < b.length; i += 4) if (b[i+3] < 30){ b[i] = R/n*.8; b[i+1] = G/n*.8; b[i+2] = B/n*.8; }
    s.remove(obj); return dataTex(b, px, px, true, false);
  }
  function crossGeo(w, h, n = 2){ const C = cards(); for (let i = 0; i < n; i++){ const a = i*Math.PI/n; C.add(V(0, h/2, 0), V(Math.cos(a)*w/2, 0, Math.sin(a)*w/2), V(0, h/2, 0), V(0, 1, 0), [1, 1, 1]); } return C.geo(); }

  // ---- Nachbearbeitung: HDR-Bild mit Kantenglättung, Lichtschein, Sonnenstrahlen, Filmkurve ----
  class Post {
    constructor(r, o = {}){
      this.r = r; this.o = Object.assign({ bloom:.22, thr:1, vig:.22, sat:1.04, rays:0, contrast:1.04 }, o); this.sun = new T.Vector3(.5, .5, 0);
      this.on = !LOW && r.capabilities.isWebGL2 && !!r.extensions.get('EXT_color_buffer_float'); if (!this.on) return;
      this.cam = new T.OrthographicCamera(-1, 1, 1, -1, 0, 1); this.q = new T.Mesh(new T.PlaneGeometry(2, 2)); this.q.frustumCulled = false; this.s = new T.Scene(); this.s.add(this.q);
      const vs = 'varying vec2 vUv; void main(){ vUv = uv; gl_Position = vec4(position.xy, 0.0, 1.0); }', mk = (u, f, x = {}) => new T.ShaderMaterial(Object.assign({ uniforms:u, vertexShader:vs, fragmentShader:f, depthTest:false, depthWrite:false, toneMapped:false }, x));
      this.down = mk({ t:{ value:null }, px:{ value:new T.Vector2() }, thr:{ value:0 } }, `varying vec2 vUv; uniform sampler2D t; uniform vec2 px; uniform float thr;
        vec3 s(vec2 o){ return min(texture2D(t, vUv + o*px).rgb, vec3(40.0)); }
        void main(){ vec3 c = s(vec2(0.))*.25 + (s(vec2(-1.,-1.)) + s(vec2(1.,-1.)) + s(vec2(-1.,1.)) + s(vec2(1.,1.)))*.125 + (s(vec2(-2.,0.)) + s(vec2(2.,0.)) + s(vec2(0.,-2.)) + s(vec2(0.,2.)))*.0625;
          if (thr > 0.){ float l = max(c.r, max(c.g, c.b)); c *= max(0., l - thr)/max(l, .0001); } gl_FragColor = vec4(c, 1.); }`);
      this.up = mk({ t:{ value:null }, px:{ value:new T.Vector2() } }, `varying vec2 vUv; uniform sampler2D t; uniform vec2 px; void main(){ vec3 c = vec3(0.); for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) c += texture2D(t, vUv + vec2(float(x), float(y))*px).rgb*(x == 0 ? 2. : 1.)*(y == 0 ? 2. : 1.); gl_FragColor = vec4(c/16., 1.); }`, { blending:T.AdditiveBlending, transparent:true });
      this.fin = mk({ t:{ value:null }, b:{ value:null }, ex:{ value:1 }, kb:{ value:0 }, vig:{ value:0 }, sat:{ value:1 }, con:{ value:1 }, tm:{ value:0 }, rays:{ value:0 }, sun:{ value:this.sun } }, `varying vec2 vUv; uniform sampler2D t, b; uniform float ex, kb, vig, sat, con, tm, rays; uniform vec3 sun;
        vec3 aces(vec3 c){ c *= ex/.6; c = mat3(.59719,.076,.0284,.35458,.90834,.13383,.04823,.01566,.83777)*c; c = (c*(c + .0245786) - .000090537)/(c*(.983729*c + .4329510) + .238081); return clamp(mat3(1.60475,-.10208,-.00327,-.53108,1.10813,-.07276,-.07367,-.00605,1.07602)*c, 0., 1.); }
        void main(){ vec3 c = texture2D(t, vUv).rgb + texture2D(b, vUv).rgb*kb;
          if (rays > 0.){ vec2 d = (sun.xy - vUv)/28.; vec2 p = vUv; float w = 1.; vec3 r = vec3(0.); for (int i = 0; i < 28; i++){ p += d; r += texture2D(b, p).rgb*w; w *= .94; } c += r*rays/28.; }
          c = aces(c); float l = dot(c, vec3(.2126, .7152, .0722)); c = mix(vec3(l), c, sat); c = pow(max(c, 0.), vec3(con));
          vec2 q = vUv - .5; c *= 1. - vig*smoothstep(.12, .62, dot(q, q)*1.35);
          c = mix(c*12.92, 1.055*pow(max(c, vec3(.0031308)), vec3(1./2.4)) - .055, step(.0031308, c));
          c += (fract(sin(dot(gl_FragCoord.xy + tm, vec2(12.9898, 78.233)))*43758.5453) - .5)*.012; gl_FragColor = vec4(c, 1.); }`);
      r.toneMapping = T.NoToneMapping;
    }
    size(w, h){ if (!this.on) return; const k = this.r.getPixelRatio(); w = Math.max(2, w*k | 0); h = Math.max(2, h*k | 0); if (w === this.w && h === this.h) return; this.w = w; this.h = h;
      if (this.rt){ this.rt.dispose(); this.m.forEach(m => m.dispose()); }
      const P = { type:T.HalfFloatType, format:T.RGBAFormat, minFilter:T.LinearFilter, magFilter:T.LinearFilter, stencilBuffer:false };
      this.rt = new T.WebGLMultisampleRenderTarget(w, h, P); this.rt.samples = 4; this.m = []; for (let i = 0; i < 6; i++){ w = Math.max(2, w >> 1); h = Math.max(2, h >> 1); this.m.push(new T.WebGLRenderTarget(w, h, Object.assign({ depthBuffer:false }, P))); } }
    pass(mat, to){ this.q.material = mat; this.r.setRenderTarget(to); this.r.render(this.s, this.cam); }
    render(scene, cam){ const r = this.r; if (!this.on) return r.render(scene, cam);
      const D = this.down.uniforms, U = this.up.uniforms, F = this.fin.uniforms, m = this.m, o = this.o;
      r.setRenderTarget(this.rt); r.render(scene, cam); const ac = r.autoClear, sh = r.shadowMap.autoUpdate; r.shadowMap.autoUpdate = false;
      let src = this.rt; m.forEach((t, i) => { D.t.value = src.texture; D.px.value.set(1/src.width, 1/src.height); D.thr.value = i ? 0 : o.thr; this.pass(this.down, t); src = t; });
      r.autoClear = false; for (let i = m.length - 1; i > 0; i--){ U.t.value = m[i].texture; U.px.value.set(1/m[i].width, 1/m[i].height); this.pass(this.up, m[i-1]); } r.autoClear = ac;
      F.t.value = this.rt.texture; F.b.value = m[0].texture; F.ex.value = r.toneMappingExposure; F.kb.value = o.bloom; F.vig.value = o.vig; F.sat.value = o.sat; F.con.value = o.contrast; F.tm.value = performance.now() % 1000; F.rays.value = o.rays; this.pass(this.fin, null); r.shadowMap.autoUpdate = sh; }
  }
  // Auflösung automatisch senken, wenn das Bild ruckelt
  function adaptive(renderer, resize){ let n = 0, sum = 0, pr = renderer.getPixelRatio();
    return dt => { if (document.hidden || dt > .3) return; sum += dt; if (++n < 90) return; const a = sum/n; n = sum = 0; if (a > 1/38 && pr > .7){ pr = Math.max(.7, pr*.85); renderer.setPixelRatio(pr); resize(); } }; }
  return { LOW, rnd, field, pixTex, normalTex, dataTex, cutoutTex, mixc, noise, nA, nB, nC, noiseN, leafTex, needleTex, cards, blobCards, join, limb, broadleaf, bush, spruce, leafMat, leafDepth, weather, tire, bake, impostor, crossGeo, Post, adaptive, backFix, V };
})();
