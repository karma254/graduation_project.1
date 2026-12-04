import * as THREE from 'three';
import { OrbitControls } from '../vendor/three/OrbitControls.js';

// Part IDs are stable so a production asset can replace this schematic model.
export function createPumpScene(host, onSelect, onError) {
    const scene = new THREE.Scene();
    scene.background = new THREE.Color('#edf1f2');
    const camera = new THREE.PerspectiveCamera(38, 1, 0.1, 100);
    const renderer = new THREE.WebGLRenderer({ antialias: true, preserveDrawingBuffer: true });
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    renderer.shadowMap.enabled = true;
    renderer.shadowMap.type = THREE.PCFSoftShadowMap;
    renderer.outputColorSpace = THREE.SRGBColorSpace;
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 1.25;
    renderer.domElement.setAttribute('aria-label', '离心泵三维结构模型');
    renderer.domElement.setAttribute('role', 'img');
    host.appendChild(renderer.domElement);
    const controls = new OrbitControls(camera, renderer.domElement);
    controls.enableDamping = true;
    controls.minDistance = 6;
    controls.maxDistance = 19;
    controls.maxPolarAngle = Math.PI / 2.05;
    controls.autoRotateSpeed = 0.65;
    scene.add(new THREE.HemisphereLight(0xffffff, 0x71808d, 2.5));
    const light = new THREE.DirectionalLight(0xffffff, 4);
    light.position.set(-3, 8, 5);
    light.castShadow = true;
    light.shadow.mapSize.set(2048, 2048);
    Object.assign(light.shadow.camera, { left: -7, right: 7, top: 7, bottom: -7 });
    light.shadow.bias = -0.001;
    scene.add(light);
    const fill = new THREE.DirectionalLight(0xd5ecff, 2);
    fill.position.set(5, 4, -4);
    scene.add(fill);

    const material = (color, metalness = 0.45, roughness = 0.4) => new THREE.MeshStandardMaterial({ color, metalness, roughness });
    const teal = material(0x257b80), steel = material(0xa5b2bb, 0.8, 0.28);
    const dark = material(0x39464c), blue = material(0x416879), gold = material(0xd9a245);
    const parts = {}, pickables = [], home = {};
    ['pump', 'bearing', 'coupling', 'motor', 'pipe', 'base'].forEach(id => {
        parts[id] = new THREE.Group();
        parts[id].userData.part = id;
        scene.add(parts[id]);
    });
    function mesh(id, geometry, mat, x, y, z, rz = 0) {
        const object = new THREE.Mesh(geometry, mat.clone());
        object.position.set(x, y, z);
        object.rotation.z = rz;
        object.castShadow = true;
        object.receiveShadow = true;
        object.userData.part = id;
        object.userData.original = object.material.clone();
        parts[id].add(object);
        pickables.push(object);
        return object;
    }
    const box = (id, w, h, d, mat, x, y, z) => mesh(id, new THREE.BoxGeometry(w, h, d), mat, x, y, z);
    const cylinder = (id, r, h, mat, x, y, z, axis = 'x') => mesh(id, new THREE.CylinderGeometry(r, r, h, 48), mat, x, y, z, axis === 'x' ? Math.PI / 2 : 0);
    const ring = (id, r, tube, mat, x, y, z, vertical = false) => {
        const object = mesh(id, new THREE.TorusGeometry(r, tube, 12, 64), mat, x, y, z);
        object.rotation.y = vertical ? 0 : Math.PI / 2;
        if (vertical) object.rotation.x = Math.PI / 2;
        return object;
    };
    function flange(id, x, y, radius, axis = 'x') {
        cylinder(id, radius, 0.13, steel, x, y, 0, axis);
        for (let i = 0; i < 8; i++) {
            const a = i * Math.PI / 4;
            cylinder(id, 0.045, 0.19, dark, axis === 'x' ? x : x + Math.cos(a) * radius * 0.8,
                axis === 'x' ? y + Math.cos(a) * radius * 0.8 : y, Math.sin(a) * radius * 0.8, axis);
        }
    }
    box('base', 6.5, 0.2, 1.9, dark, 0, 0.22, 0);
    [-0.75, 0.75].forEach(z => {
        box('base', 6.5, 0.15, 0.17, steel, 0, 0.075, z);
        [-2.75, 2.75].forEach(x => cylinder('base', 0.09, 0.12, steel, x, 0.36, z, 'y'));
    });
    // Motor body, fan housing, cooling fins, terminal box and mounting feet.
    cylinder('motor', 0.61, 1.85, teal, 1.65, 1.13, 0);
    cylinder('motor', 0.65, 0.22, dark, 2.64, 1.13, 0);
    cylinder('motor', 0.49, 0.15, steel, 0.65, 1.13, 0);
    for (let i = 0; i < 24; i++) {
        const a = i * Math.PI / 12;
        const fin = box('motor', 1.65, 0.095, 0.05, teal, 1.65, 1.13 + Math.cos(a) * 0.64, Math.sin(a) * 0.64);
        fin.rotation.x = a;
    }
    for (let i = 0; i < 5; i++) ring('motor', 0.14 + i * 0.09, 0.015, steel, 2.76, 1.13, 0);
    box('motor', 0.64, 0.27, 0.53, dark, 1.6, 1.82, 0);
    box('motor', 0.32, 0.015, 0.26, steel, 1.6, 1.966, 0);
    [1, 2.25].forEach(x => [-0.44, 0.44].forEach(z => {
        box('motor', 0.38, 0.33, 0.28, teal, x, 0.48, z);
        cylinder('motor', 0.065, 0.09, steel, x, 0.4, z * 1.35, 'y');
    }));
    cylinder('coupling', 0.13, 1.05, steel, 0, 1.13, 0);
    [-0.24, 0.24].forEach(x => cylinder('coupling', 0.32, 0.22, gold, x, 1.13, 0));
    cylinder('coupling', 0.27, 0.2, dark, 0, 1.13, 0);
    cylinder('bearing', 0.4, 0.57, steel, -0.79, 1.13, 0);
    cylinder('bearing', 0.44, 0.12, dark, -0.52, 1.13, 0);
    box('bearing', 0.53, 0.48, 0.6, blue, -0.79, 0.63, 0);
    cylinder('bearing', 0.09, 0.17, gold, -0.79, 1.61, 0, 'y');
    cylinder('pump', 0.84, 0.66, blue, -1.7, 1.14, 0);
    ring('pump', 0.72, 0.14, blue, -2.08, 1.14, 0);
    cylinder('pump', 0.7, 0.12, steel, -2.13, 1.14, 0);
    for (let i = 0; i < 12; i++) {
        const a = i * Math.PI / 6;
        cylinder('pump', 0.048, 0.19, dark, -2.2, 1.14 + Math.cos(a) * 0.63, Math.sin(a) * 0.63);
    }
    box('pump', 0.68, 0.32, 1.1, blue, -1.7, 0.47, 0);
    cylinder('pipe', 0.29, 0.91, blue, -2.64, 1.14, 0);
    flange('pipe', -3.08, 1.14, 0.45);
    cylinder('pipe', 0.215, 0.016, dark, -3.155, 1.14, 0);
    cylinder('pipe', 0.22, 0.6, blue, -1.7, 2.08, 0, 'y');
    flange('pipe', -1.7, 2.4, 0.38, 'y');
    cylinder('pipe', 0.155, 0.014, dark, -1.7, 2.48, 0, 'y');

    const floor = new THREE.Mesh(new THREE.PlaneGeometry(120, 120), material(0xedf1f2, 0, 0.95));
    floor.rotation.x = -Math.PI / 2;
    floor.position.y = -0.03;
    floor.receiveShadow = true;
    scene.add(floor);
    const grid = new THREE.GridHelper(16, 32, 0xbdc9cd, 0xd6dfe2);
    grid.position.y = -0.02;
    grid.material.transparent = true;
    grid.material.opacity = 0.46;
    scene.add(grid);
    let selected = 'bearing', transparent = false, isolated = false, statuses = {}, exploded = 0, frame = 0, disposed = false;
    const offsets = { motor: [1.2, 0, 0], coupling: [0.25, 0.7, 0], bearing: [-0.2, 0.55, 0], pump: [-0.7, 0.15, 0], pipe: [-1.05, 0.7, 0], base: [0, 0, 0] };
    function appearance() {
        pickables.forEach(object => {
            const id = object.userData.part, mat = object.material;
            mat.copy(object.userData.original);
            const warn = statuses[id] === 'alert';
            mat.emissive.set(warn ? 0xba3225 : id === selected ? 0x147a80 : 0x000000);
            mat.emissiveIntensity = warn ? 0.27 : 0.2;
            mat.transparent = transparent && id !== selected;
            mat.opacity = mat.transparent ? 0.23 : 1;
            mat.depthWrite = !mat.transparent;
            object.visible = !isolated || id === selected;
        });
        outline.visible = !isolated;
        outline.setFromObject(parts[selected]);
        outline.material.color.set(statuses[selected] === 'alert' ? 0xd35243 : 0x128b8d);
    }
    const outline = new THREE.BoxHelper(parts[selected], 0x128b8d);
    scene.add(outline);
    function resize() {
        const { width, height } = host.getBoundingClientRect();
        if (!width || !height) return;
        renderer.setSize(width, height);
        camera.aspect = width / height;
        camera.updateProjectionMatrix();
    }
    function view(name = 'iso') {
        const aspect = host.clientWidth / Math.max(host.clientHeight, 1);
        const scale = aspect < 1.2 ? 1.32 : 0.83;
        const positions = { iso: [-8, 6.1, 8.8], front: [0, 3, 11], side: [-11, 3, 0], top: [0, 12, 0.01] };
        camera.position.fromArray(positions[name] || positions.iso).multiplyScalar(scale);
        controls.target.set(0, 1.05, 0);
        controls.update();
    }
    let down = null;
    const pointerDown = event => { down = [event.clientX, event.clientY]; };
    const pointerUp = event => {
        if (!down || Math.hypot(event.clientX - down[0], event.clientY - down[1]) > 5) return;
        const rect = renderer.domElement.getBoundingClientRect();
        const ray = new THREE.Raycaster();
        ray.setFromCamera(new THREE.Vector2((event.clientX - rect.left) / rect.width * 2 - 1, -(event.clientY - rect.top) / rect.height * 2 + 1), camera);
        const hit = ray.intersectObjects(pickables.filter(object => object.visible))[0];
        if (hit) onSelect(hit.object.userData.part);
        down = null;
    };
    const lost = event => { event.preventDefault(); onError('三维渲染连接中断，请重新进入此页面'); };
    renderer.domElement.addEventListener('pointerdown', pointerDown);
    renderer.domElement.addEventListener('pointerup', pointerUp);
    renderer.domElement.addEventListener('webglcontextlost', lost);
    const observer = new ResizeObserver(resize);
    observer.observe(host);
    Object.keys(parts).forEach(id => { home[id] = parts[id].position.clone(); });
    resize(); view(); appearance();
    function animate() {
        if (disposed) return;
        frame = requestAnimationFrame(animate);
        controls.update();
        renderer.render(scene, camera);
    }
    animate();
    return {
        select(id) { if (parts[id]) { selected = id; appearance(); } },
        setStatus(value) { statuses = value; appearance(); },
        view,
        zoom(factor) { camera.position.sub(controls.target).multiplyScalar(factor).add(controls.target); controls.update(); },
        setOptions(options) {
            transparent = options.transparent; isolated = options.isolated;
            controls.autoRotate = options.rotate;
            exploded = Number(options.exploded) / 100;
            Object.keys(parts).forEach(id => parts[id].position.copy(home[id]).add(new THREE.Vector3(...offsets[id]).multiplyScalar(exploded)));
            appearance();
        },
        dispose() {
            disposed = true; cancelAnimationFrame(frame); observer.disconnect(); controls.dispose();
            renderer.domElement.removeEventListener('pointerdown', pointerDown);
            renderer.domElement.removeEventListener('pointerup', pointerUp);
            renderer.domElement.removeEventListener('webglcontextlost', lost);
            scene.traverse(object => {
                if (object.geometry) object.geometry.dispose();
                if (object.material) [].concat(object.material).forEach(mat => mat.dispose());
                if (object.userData.original) object.userData.original.dispose();
            });
            [teal, steel, dark, blue, gold].forEach(mat => mat.dispose());
            renderer.dispose(); renderer.forceContextLoss(); renderer.domElement.remove();
        }
    };
}
