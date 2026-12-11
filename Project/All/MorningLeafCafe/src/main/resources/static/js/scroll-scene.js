import * as THREE from 'https://cdn.jsdelivr.net/npm/three@0.187.0/build/three.module.js';

const MIN_WIDTH = 768;
const EASING = 0.08;
const BEAN_COUNT = 10;
const LEAF_COUNT = 6;

const PRIMARY = 0x118B50;
const SAGE = 0x5DB996;
const LIME = 0xE3F0AF;
const CREAM = 0xFBF6E9;
const COFFEE = 0x5A3A22;

const canvas = document.getElementById('scroll-scene');
const photo = document.getElementById('scroll-scene-fallback');
const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)');

let renderer = null;
let scene = null;
let camera = null;
let cupGroup = null;
let beans = [];
let leaves = [];
let running = false;
let frameId = 0;
let progress = 0;
//0 at the top of the page, 1 when the hero has scrolled away
let webglFailed = false;

function canRun() {
    if (webglFailed) {
        return false;
    }
    if (reducedMotion.matches) {
        return false;
    }
    if (window.innerWidth < MIN_WIDTH) {
        return false;
    }
    return true;
}

function material(color) {
    return new THREE.MeshStandardMaterial({ color: color, roughness: 0.6 });
}

function buildScene() {
    renderer = new THREE.WebGLRenderer({ canvas: canvas, antialias: true, alpha: true });
    renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));

    scene = new THREE.Scene();
    camera = new THREE.PerspectiveCamera(40, 1, 0.1, 100);
    camera.position.set(0, 2, 8);

    scene.add(new THREE.AmbientLight(0xffffff, 1.2));
    const sun = new THREE.DirectionalLight(0xffffff, 2);
    sun.position.set(3, 5, 4);
    scene.add(sun);

    //Cup on a saucer, built from basic shapes
    cupGroup = new THREE.Group();
    const saucer = new THREE.Mesh(new THREE.CylinderGeometry(1.7, 1.5, 0.15, 48), material(LIME));
    saucer.position.y = -0.8;
    const cup = new THREE.Mesh(new THREE.CylinderGeometry(1, 0.75, 1.4, 48), material(CREAM));
    const coffee = new THREE.Mesh(new THREE.CircleGeometry(0.93, 48), material(COFFEE));
    coffee.rotation.x = -Math.PI / 2;
    coffee.position.y = 0.71;   // just above the cup's top (0.7) so it is not hidden
    const handle = new THREE.Mesh(new THREE.TorusGeometry(0.38, 0.09, 16, 32, Math.PI), material(CREAM));
    handle.rotation.z = -Math.PI / 2;
    handle.position.x = 0.95;
    cupGroup.add(saucer, cup, coffee, handle);
    scene.add(cupGroup);

    //Coffee beans: squashed spheres on a ring around the cup
    const beanGeometry = new THREE.SphereGeometry(0.22, 16, 12);
    for (let i = 0; i < BEAN_COUNT; i++) {
        const bean = new THREE.Mesh(beanGeometry, material(COFFEE));
        bean.scale.set(1, 0.7, 0.5);
        bean.userData.angle = (i / BEAN_COUNT) * Math.PI * 2;
        bean.userData.height = Math.sin(i * 1.7) * 0.8;
        beans.push(bean);
        scene.add(bean);
    }

    //Leaves: flat ellipsoids that drift down while scrolling
    const leafGeometry = new THREE.SphereGeometry(0.45, 16, 12);
    for (let i = 0; i < LEAF_COUNT; i++) {
        let color = SAGE;
        if (i % 2 === 0) {
            color = PRIMARY;
        }
        const leaf = new THREE.Mesh(leafGeometry, material(color));
        leaf.scale.set(1, 0.08, 0.45);
        leaf.userData.x = (i - (LEAF_COUNT - 1) / 2) * 1.3;
        leaf.userData.y = 2.2 + (i % 3) * 0.5;
        leaf.userData.spin = 0.5 + i * 0.2;
        leaves.push(leaf);
        scene.add(leaf);
    }
}

function resize() {
    const width = canvas.clientWidth;
    const height = canvas.clientHeight;
    if (width === 0 || height === 0) {
        return;
    }
    renderer.setSize(width, height, false);
    camera.aspect = width / height;
    camera.updateProjectionMatrix();
}

function scrollTarget() {
    const heroHeight = canvas.parentElement.offsetHeight;
    let target = window.scrollY / heroHeight;
    if (target < 0) {
        target = 0;
    }
    if (target > 1) {
        target = 1;
    }
    return target;
}

function placeObjects(time) {
    cupGroup.rotation.y = progress * Math.PI * 1.5;
    cupGroup.position.y = Math.sin(time * 0.8) * 0.05;

    for (const bean of beans) {
        const angle = bean.userData.angle + progress * Math.PI * 2;
        bean.position.set(Math.cos(angle) * 2.4, bean.userData.height, Math.sin(angle) * 2.4);
        bean.rotation.set(angle, angle * 0.5, 0);
    }

    for (const leaf of leaves) {
        leaf.position.set(leaf.userData.x, leaf.userData.y - progress * 4, -1.5);
        // Tilted 1.1 rad toward the camera, otherwise a flat leaf is seen edge-on as a line
        leaf.rotation.set(1.1 + progress * leaf.userData.spin * 4, 0, 0.4 + progress * leaf.userData.spin);
    }

    camera.position.y = 2 - progress * 1.5;
    camera.lookAt(0, 0, 0);
}

function tick(now) {
    frameId = requestAnimationFrame(tick);

    // Hero is off screen: nothing to draw
    if (canvas.getBoundingClientRect().bottom < 0) {
        return;
    }
    progress = progress + (scrollTarget() - progress) * EASING;
    placeObjects(now / 1000);
    renderer.render(scene, camera);
}

function showScene(show) {
    if (show) {
        canvas.classList.remove('hidden');
        photo.classList.add('hidden');
    } else {
        canvas.classList.add('hidden');
        photo.classList.remove('hidden');
    }
}

function update() {
    if (canvas === null || photo === null) {
        return; // page without the hero box: nothing to do
    }
    if (!canRun()) {
        showScene(false);
        if (running) {
            cancelAnimationFrame(frameId);
            running = false;
        }
        return;
    }

    if (renderer === null) {
        try {
            buildScene();
        } catch (error) {
            // No WebGL in this browser: keep the photo
            console.warn('3D hero scene is off:', error);
            webglFailed = true;
            return;
        }
    }
    showScene(true);
    resize();
    if (!running) {
        running = true;
        progress = scrollTarget();
        frameId = requestAnimationFrame(tick);
    }
}

window.addEventListener('resize', update);
reducedMotion.addEventListener('change', update);
update();