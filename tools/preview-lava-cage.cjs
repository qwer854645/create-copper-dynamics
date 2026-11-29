// Offline preview of the user's actual lava cage model and referenced textures.
const fs = require('fs');
const sharp = require('sharp');
const {mesh, render} = require('./preview-fluid-packager.cjs');
(async () => {
    const output = 'outputs/lava-cage-user-art';
    fs.mkdirSync(output, {recursive: true});
    const faces = await mesh('ccd:block/copper_lava_basin');
    const image = await render(faces, 700, 560, [1, .85, 1], {center: [8, 8, 8], scale: 25, alphaBlend: true});
    await sharp({create: {width: 700, height: 560, channels: 4, background: '#e5e8e2'}})
        .composite([{input: image}]).png().toFile(output + '/preview.png');
    console.log(output + '/preview.png');
})().catch(error => {console.error(error); process.exitCode = 1;});
