/* Puffco+ approved vivid motion reference. Reconstructed from the exact
 * renderer shown and approved in this conversation on 5 December 2026.
 * Browser reference only: port the rendering to the existing Android stack.
 * Coordinate space: width 320, height proportional to the app viewport.
 * t is continuous active time in seconds; approved initial t = 4.
 */
(function (root) {
  'use strict';
  function createPuffcoMotionRenderer(makeCanvas) {
    const tau = Math.PI * 2;
    const field = makeCanvas(96, 176);
    field.width = 96; field.height = 176;
    const fx = field.getContext('2d');
    const smokeImage = fx.createImageData(96, 176);
    const random = new Float32Array(256 * 256);
    let seed = 30419;
    for (let i = 0; i < random.length; i++) {
      seed = (Math.imul(seed, 1664525) + 1013904223) | 0;
      random[i] = (seed >>> 0) / 4294967296;
    }
    function noise(x, y) {
      const xi = Math.floor(x), yi = Math.floor(y);
      let u = x - xi, v = y - yi;
      u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v);
      const x0 = xi & 255, x1 = (xi + 1) & 255;
      const y0 = (yi & 255) * 256, y1 = ((yi + 1) & 255) * 256;
      const a = random[y0 + x0], b = random[y0 + x1];
      const c = random[y1 + x0], d = random[y1 + x1];
      return (a + (b - a) * u) * (1 - v) + (c + (d - c) * u) * v;
    }
    function fbm(x, y) {
      return noise(x, y) * .58 + noise(x * 2.03 + 31, y * 2.03 + 17) * .28
        + noise(x * 4.07 + 53, y * 4.07 + 71) * .14;
    }
    function rgba(color, alpha) { return 'rgba(' + color[0] + ',' + color[1] + ',' + color[2] + ',' + alpha + ')'; }
    function glow(c, w, h, x, y, radius, color, alpha) {
      const g = c.createRadialGradient(x * w, y * h, 0, x * w, y * h, radius * Math.max(w, h));
      g.addColorStop(0, rgba(color, alpha));
      g.addColorStop(.42, rgba(color, alpha * .55));
      g.addColorStop(1, rgba(color, 0));
      c.fillStyle = g; c.fillRect(0, 0, w, h);
    }
    function smoke(c, w, h, t, warm = false) {
      const data = smokeImage.data, time = t * (warm ? .18 : .12);
      for (let y = 0; y < 176; y++) for (let x = 0; x < 96; x++) {
        const nx = x / 96, ny = y / 176;
        const warp = fbm(nx * 2.8 + time * .22, ny * 3.5 - time * .48);
        const curl = fbm(nx * 3.3 + warp * 2.9 + time * .16, ny * 4.2 - time * .8 + warp * 1.7);
        const detail = fbm(nx * 6 + curl * 2.4 - time * .12, ny * 7.5 - time * .9);
        const crest = Math.pow(Math.max(0, 1 - Math.abs(curl - .51) * 3.3), 2.1);
        const opacity = Math.min(.82, Math.max(0, crest * .83 + detail * .25 - .25));
        const i = (y * 96 + x) * 4;
        if (warm) { data[i] = 230; data[i + 1] = 75 + detail * 70; data[i + 2] = 35 + warp * 35; }
        else { data[i] = 170 + detail * 51; data[i + 1] = 168 + detail * 46; data[i + 2] = 193 + detail * 47; }
        data[i + 3] = Math.floor(opacity * 255 * (warm ? .76 : .7));
      }
      fx.putImageData(smokeImage, 0, 0);
      c.save(); c.filter = 'blur(5px)'; c.drawImage(field, 0, 0, w, h); c.restore();
    }
    function rainbow(c, w, h, t) {
      const g = c.createLinearGradient(-w * .4 + Math.sin(t * .24) * w * .35, h * .05, w * 1.5, h * .9);
      const hue = (t * 11) % 360;
      for (let i = 0; i <= 8; i++) g.addColorStop(i / 8, 'hsl(' + ((hue + i * 48) % 360) + ' 86% 25%)');
      c.fillStyle = g; c.fillRect(0, 0, w, h);
      glow(c, w, h, .5 + Math.sin(t * .26) * .38, .29 + Math.cos(t * .19) * .17, .43, [120, 140, 255], .43);
      glow(c, w, h, .2 + Math.cos(t * .18) * .18, .72, .42, [255, 100, 179], .32);
    }
    function aurora(c, w, h, t) {
      glow(c, w, h, .18, .25, .6, [0, 111, 109], .52);
      glow(c, w, h, .8, .74, .6, [91, 38, 173], .54);
      c.save(); c.filter = 'blur(13px)';
      const colors = [[41, 248, 182], [43, 190, 231], [162, 90, 250]];
      for (let k = 0; k < 3; k++) {
        c.beginPath();
        for (let n = -2; n <= 24; n++) {
          const y = n / 22 * h;
          const x = w * (.2 + k * .28 + Math.sin(n * .29 - t * .43 + k * .7) * .16 + Math.sin(n * .13 + t * .3) * .08);
          if (n === -2) c.moveTo(x, y); else c.lineTo(x, y);
        }
        c.lineWidth = w * (.12 + k * .02); c.strokeStyle = rgba(colors[k], .38); c.stroke();
      }
      c.restore();
    }
    function prism(c, w, h, t) {
      glow(c, w, h, .7, .4, .6, [38, 70, 165], .65);
      c.save(); c.translate(w * .5, h * .5); c.rotate(-.45 + Math.sin(t * .18) * .13); c.filter = 'blur(8px)';
      const colors = [[72, 228, 247], [205, 94, 250], [245, 131, 184], [245, 194, 99]];
      for (let k = -3; k < 5; k++) {
        const x = Math.sin(t * .27) * w * .28 + k * w * .28;
        const g = c.createLinearGradient(x, 0, x + w * .27, 0);
        g.addColorStop(0, rgba(colors[(k + 4) % 4], 0));
        g.addColorStop(.45, rgba(colors[(k + 4) % 4], .42));
        g.addColorStop(1, rgba(colors[(k + 4) % 4], 0));
        c.fillStyle = g; c.fillRect(x, -h, w * .29, h * 2);
      }
      c.restore();
    }
    function ember(c, w, h, t) {
      glow(c, w, h, .5 + Math.sin(t * .24) * .2, .86, .65, [213, 57, 13], .48 + Math.sin(t * .6) * .09);
      smoke(c, w, h, t, true);
      glow(c, w, h, .26 + Math.sin(t * .3) * .15, .6, .36, [244, 135, 35], .34);
    }
    function ocean(c, w, h, t) {
      const bg = c.createLinearGradient(0, 0, w, h);
      bg.addColorStop(0, '#102e53'); bg.addColorStop(.5, '#083c4c'); bg.addColorStop(1, '#101e38');
      c.fillStyle = bg; c.fillRect(0, 0, w, h);
      for (let k = 0; k < 7; k++) {
        c.beginPath();
        for (let i = -1; i <= 30; i++) {
          const x = i / 29 * w;
          const y = h * (.06 + k * .16) + Math.sin(i * .21 + t * .55 + k * .7) * h * .064 + Math.sin(i * .13 - t * .3) * h * .027;
          if (i === -1) c.moveTo(x, y); else c.lineTo(x, y);
        }
        c.lineWidth = 18 + (k % 3) * 8;
        c.strokeStyle = rgba(k % 2 ? [54, 167, 219] : [38, 223, 196], .14);
        c.save(); c.filter = 'blur(10px)'; c.stroke(); c.restore();
        c.lineWidth = 1.5; c.strokeStyle = rgba([109, 227, 235], .13); c.stroke();
      }
    }
    function circuit(c, w, h, t) {
      glow(c, w, h, .22 + Math.sin(t * .24) * .13, .33, .5, [27, 121, 188], .56);
      glow(c, w, h, .8, .76 + Math.cos(t * .25) * .12, .48, [167, 46, 169], .5);
      c.save(); c.lineWidth = 1; c.strokeStyle = 'rgba(111,171,207,.11)';
      for (let i = 0; i < 9; i++) {
        const x = w * (i + .5) / 9;
        c.beginPath(); c.moveTo(x, 0); c.lineTo(x, h * .26); c.lineTo(x + w * .09, h * .3);
        c.lineTo(x + w * .09, h * .73); c.lineTo(x - w * .06, h * .79); c.lineTo(x - w * .06, h); c.stroke();
      }
      c.lineWidth = 2.2; c.setLineDash([40, 140]); c.lineDashOffset = -t * 28;
      for (let k = 0; k < 4; k++) {
        const x = w * (.08 + k * .28);
        c.beginPath(); c.moveTo(x, 0); c.lineTo(x, h * .23); c.lineTo(x + w * .1, h * .29);
        c.lineTo(x + w * .1, h * .76); c.lineTo(x - w * .04, h * .82); c.lineTo(x - w * .04, h);
        c.strokeStyle = k % 2 ? 'rgba(243,98,228,.68)' : 'rgba(72,223,252,.72)'; c.stroke();
      }
      c.restore();
    }
    function sunset(c, w, h, t) {
      const colors = [[245, 92, 89], [235, 138, 53], [170, 68, 146], [100, 62, 182]];
      for (let k = 0; k < 6; k++) {
        const a = t * .17 + k * 2.1;
        glow(c, w, h, .5 + Math.cos(a) * .46, .49 + Math.sin(a * .79 + k) * .4, .47, colors[k % 4], .61);
      }
    }
    function mist(c, w, h, t) {
      glow(c, w, h, .3, .45, .6, [73, 60, 112], .4); smoke(c, w, h, t, false);
      glow(c, w, h, .7 + Math.sin(t * .18) * .2, .35 + Math.cos(t * .12) * .1, .38, [117, 99, 170], .23);
    }
    function orbit(c, w, h, t) {
      glow(c, w, h, .5, .35, .58, [50, 37, 137], .44);
      c.save(); c.translate(w * .5, h * .32); c.scale(1, 1.25);
      const colors = [[83, 207, 249], [192, 119, 247], [250, 128, 191], [119, 239, 210]];
      for (let k = 0; k < 4; k++) {
        const r = w * (.25 + k * .055), a = t * (.3 + k * .035) + k * tau / 4;
        c.beginPath(); c.arc(0, 0, r, a, a + Math.PI * 1.1);
        c.lineWidth = 12 + k * 2; c.strokeStyle = rgba(colors[k], .43);
        c.save(); c.filter = 'blur(11px)'; c.stroke(); c.restore();
        c.lineWidth = 2; c.strokeStyle = rgba(colors[k], .3); c.stroke();
      }
      c.restore();
      glow(c, w, h, .5 + Math.cos(t * .35) * .38, .44 + Math.sin(t * .35) * .24, .33, [178, 109, 240], .44);
    }
    function bloom(c, w, h, t) {
      const colors = [[140, 60, 184], [192, 68, 138], [77, 72, 184], [141, 56, 136]];
      for (let k = 0; k < 7; k++) {
        const a = t * .16 + k * 2.4;
        const x = .5 + Math.sin(a) * .42, y = .48 + Math.cos(a * .83 + k) * .39;
        const r = .24 + (.5 + .5 * Math.sin(t * .5 + k)) * .18;
        glow(c, w, h, x, y, r, colors[k % 4], .64);
      }
    }
    const renderers = [rainbow, aurora, prism, ember, ocean, circuit, sunset, mist, orbit, bloom];
    const names = ['Chromatic Fade', 'Aurora Drift', 'Prism Flow', 'Ember Breathing', 'Ocean Current', 'Neon Circuit', 'Sunset Melt', 'Lunar Mist', 'Spectrum Orbit', 'Velvet Bloom'];
    const accents = [[118, 165, 255], [78, 225, 184], [206, 135, 246], [239, 153, 82], [81, 211, 231], [107, 219, 239], [245, 160, 133], [189, 176, 218], [176, 157, 249], [210, 129, 193]];
    function draw(c, w, h, index, t = 4, amount = 1) {
      if (index < 0 || index >= renderers.length) throw new RangeError('Unknown motion preset');
      c.globalAlpha = 1; c.fillStyle = '#0d0e14'; c.fillRect(0, 0, w, h);
      c.save(); c.globalAlpha = .18 + amount * .82; renderers[index](c, w, h, t); c.restore();
      const shade = c.createRadialGradient(w * .5, h * .42, w * .15, w * .5, h * .42, h * .72);
      shade.addColorStop(0, 'rgba(3,4,10,0)'); shade.addColorStop(1, 'rgba(3,4,10,.28)');
      c.fillStyle = shade; c.fillRect(0, 0, w, h);
    }
    return { draw, renderers, names, accents, rgba };
  }
  if (typeof module !== 'undefined' && module.exports) module.exports = createPuffcoMotionRenderer;
  else root.createPuffcoMotionRenderer = createPuffcoMotionRenderer;
})(typeof globalThis !== 'undefined' ? globalThis : this);
