// Emotes de Bonth. Se usan igual en la vista previa 3D del launcher y en el script de Figura.
// Cada eje es una pista [base, amplitud, frecuencia(Hz), fase(rad), velocidad(grados/s)]:
//   angulo = base + amplitud * sin(2*pi*frecuencia*t + fase) + velocidad * t   (grados)
// Convencion: la misma del modelo de Minecraft (rx negativo = brazo hacia delante, rz positivo = brazo derecho hacia fuera).
(function (root) {
  const z = [0, 0, 0, 0, 0];
  const PI = Math.PI;
  const EMOTES = [
    { id: 'saludo', name: 'Saludo', item: 'minecraft:feather', dur: 3.2, loop: false, parts: {
      RightArm: [z, z, [150, 18, 1.8, 0, 0]], Head: [[0, 0, 0, 0, 0], [0, 10, 0.6, 0, 0], z] } },
    { id: 'baile', name: 'Baile', item: 'minecraft:note_block', dur: 4, loop: true, parts: {
      RightArm: [z, z, [120, 35, 1.5, 0, 0]], LeftArm: [z, z, [-120, 35, 1.5, PI, 0]],
      Body: [z, [0, 14, 0.75, 0, 0], z], Head: [[0, 6, 1.5, 0, 0], z, [0, 8, 0.75, 0, 0]],
      RightLeg: [[0, 22, 1.5, 0, 0], z, z], LeftLeg: [[0, 22, 1.5, PI, 0], z, z] } },
    { id: 'aplauso', name: 'Aplaudir', item: 'minecraft:slime_ball', dur: 3, loop: true, parts: {
      RightArm: [[-75, 0, 0, 0, 0], [-18, 18, 3.2, 0, 0], z], LeftArm: [[-75, 0, 0, 0, 0], [18, -18, 3.2, 0, 0], z],
      Head: [[8, 0, 0, 0, 0], z, z] } },
    { id: 'musculos', name: 'Musculos', item: 'minecraft:iron_ingot', dur: 3, loop: true, parts: {
      RightArm: [[-35, 6, 2, 0, 0], z, [105, 4, 2, 0, 0]], LeftArm: [[-35, 6, 2, PI, 0], z, [-105, 4, 2, PI, 0]],
      Head: [[-8, 0, 0, 0, 0], z, z], Body: [[0, 0, 0, 0, 0], [0, 6, 1, 0, 0], z] } },
    { id: 'giro', name: 'Giro', item: 'minecraft:compass', dur: 3, loop: true, parts: {
      Body: [z, [0, 0, 0, 0, 540], z], RightArm: [z, z, [90, 0, 0, 0, 0]], LeftArm: [z, z, [-90, 0, 0, 0, 0]] } },
    { id: 'pensar', name: 'Pensar', item: 'minecraft:book', dur: 4, loop: true, parts: {
      RightArm: [[-105, 2, 1, 0, 0], [-35, 0, 0, 0, 0], z], Head: [[14, 3, 0.5, 0, 0], [12, 8, 0.4, 0, 0], z],
      LeftArm: [[-5, 0, 0, 0, 0], z, [-6, 0, 0, 0, 0]] } },
    { id: 'militar', name: 'Saludo militar', item: 'minecraft:shield', dur: 2.5, loop: false, parts: {
      RightArm: [[-130, 0, 0, 0, 0], [-55, 0, 0, 0, 0], [20, 0, 0, 0, 0]], Head: [z, z, z] } },
    { id: 'fiesta', name: 'Celebrar', item: 'minecraft:firework_rocket', dur: 3, loop: true, parts: {
      RightArm: [z, z, [160, 12, 2.5, 0, 0]], LeftArm: [z, z, [-160, 12, 2.5, PI, 0]],
      Head: [[-10, 4, 2.5, 0, 0], z, z], RightLeg: [z, z, [4, 4, 2.5, 0, 0]], LeftLeg: [z, z, [-4, 4, 2.5, PI, 0]] } },
    { id: 'patada', name: 'Patada', item: 'minecraft:leather_boots', dur: 2.4, loop: true, parts: {
      RightLeg: [[-70, 25, 1.4, 0, 0], z, z], LeftArm: [z, z, [-45, 0, 0, 0, 0]], RightArm: [[-30, 0, 0, 0, 0], z, [30, 0, 0, 0, 0]],
      Body: [[-6, 0, 0, 0, 0], z, z] } },
    { id: 'robot', name: 'Robot', item: 'minecraft:redstone', dur: 4, loop: true, parts: {
      RightArm: [[-90, 0, 0, 0, 0], [0, 26, 1, 0, 0], z], LeftArm: [[-90, 0, 0, 0, 0], [0, -26, 1, 0, 0], z],
      Head: [z, [0, 28, 0.5, 0, 0], z] } },
    { id: 'vuelo', name: 'Vuelo', item: 'minecraft:elytra', dur: 4, loop: true, parts: {
      RightArm: [z, z, [95, 8, 1, 0, 0]], LeftArm: [z, z, [-95, 8, 1, PI, 0]], Body: [[14, 3, 1, 0, 0], z, [0, 6, 0.5, 0, 0]], Head: [[-14, 0, 0, 0, 0], z, z] } },
    { id: 'victoria', name: 'Victoria', item: 'minecraft:totem_of_undying', dur: 3, loop: true, parts: {
      RightArm: [z, z, [165, 10, 2, 0, 0]], LeftArm: [z, z, [-165, 10, 2, PI, 0]], Head: [[-12, 0, 0, 0, 0], z, z], Body: [z, [0, 8, 1, 0, 0], z] } },
    { id: 'karate', name: 'Karate', item: 'minecraft:iron_sword', dur: 3, loop: true, parts: {
      RightArm: [[-90, 40, 2, 0, 0], z, z], LeftArm: [[-60, 0, 0, 0, 0], z, [-30, 0, 0, 0, 0]], Body: [z, [0, 12, 2, 0, 0], z], RightLeg: [[-18, 0, 0, 0, 0], z, z], LeftLeg: [[14, 0, 0, 0, 0], z, z] } },
    { id: 'ola', name: 'Ola', item: 'minecraft:water_bucket', dur: 4, loop: true, parts: {
      RightArm: [z, z, [110, 60, 1, 0, 0]], LeftArm: [z, z, [-110, 60, 1, PI, 0]], Body: [z, [0, 6, 0.5, 0, 0], z] } },
    { id: 'cansado', name: 'Cansado', item: 'minecraft:clock', dur: 4, loop: true, parts: {
      Head: [[28, 5, 0.5, 0, 0], z, [0, 6, 0.5, 0, 0]], RightArm: [[6, 4, 0.5, 0, 0], z, [8, 0, 0, 0, 0]], LeftArm: [[6, 4, 0.5, PI, 0], z, [-8, 0, 0, 0, 0]], Body: [[10, 0, 0, 0, 0], z, z] } },
    { id: 'corazon', name: 'Corazon', item: 'minecraft:heart_of_the_sea', dur: 3, loop: true, parts: {
      RightArm: [[-150, 6, 1.5, 0, 0], [-25, 0, 0, 0, 0], [-35, 0, 0, 0, 0]], LeftArm: [[-150, 6, 1.5, 0, 0], [25, 0, 0, 0, 0], [35, 0, 0, 0, 0]], Head: [[0, 0, 0, 0, 0], z, [0, 6, 1, 0, 0]] } },
    { id: 'mareado', name: 'Mareado', item: 'minecraft:fermented_spider_eye', dur: 4, loop: true, parts: {
      Head: [[10, 12, 0.8, 0, 0], [0, 25, 0.8, 1.57, 0], [0, 12, 0.8, 3.14, 0]], Body: [[0, 4, 0.8, 0, 0], z, [0, 6, 0.8, 1.57, 0]], RightArm: [z, z, [40, 14, 0.8, 0, 0]], LeftArm: [z, z, [-40, 14, 0.8, PI, 0]] } },
    { id: 'sentadilla', name: 'Sentadilla', item: 'minecraft:leather_leggings', dur: 3, loop: true, parts: {
      RightLeg: [[-35, 30, 1, 0, 0], z, [4, 0, 0, 0, 0]], LeftLeg: [[-35, 30, 1, 0, 0], z, [-4, 0, 0, 0, 0]], RightArm: [[-85, 0, 0, 0, 0], z, z], LeftArm: [[-85, 0, 0, 0, 0], z, z] } },
    { id: 'disco', name: 'Disco', item: 'minecraft:jukebox', dur: 4, loop: true, parts: {
      RightArm: [z, z, [150, 0, 0, 0, 0]], LeftArm: [[-20, 12, 1.5, 0, 0], z, [-30, 10, 1.5, 0, 0]], Body: [z, [0, 16, 1.5, 0, 0], [0, 4, 1.5, 0, 0]], RightLeg: [z, z, [8, 6, 1.5, 0, 0]], LeftLeg: [z, z, [-8, 6, 1.5, PI, 0]] } },
    { id: 'tiritar', name: 'Frio', item: 'minecraft:snowball', dur: 3, loop: true, parts: {
      RightArm: [[-70, 0, 0, 0, 0], [-35, 0, 0, 0, 0], z], LeftArm: [[-70, 0, 0, 0, 0], [35, 0, 0, 0, 0], z], Head: [[10, 2, 8, 0, 0], [0, 3, 8, 0, 0], z], Body: [[8, 0, 0, 0, 0], [0, 2, 8, 0, 0], z] } },
    // ---- Navidad ----
    { id: 'campanas', name: 'Campanas', item: 'minecraft:bell', dur: 4, loop: true, parts: {
      RightArm: [[-60, 0, 0, 0, 0], z, [30, 14, 3, 0, 0]], LeftArm: [[-60, 0, 0, 0, 0], z, [-30, 14, 3, PI, 0]], Head: [z, [0, 0, 0, 0, 0], [0, 6, 1.5, 0, 0]], Body: [z, z, [0, 4, 1.5, 0, 0]] } },
    { id: 'jojojo', name: 'Jo jo jo', item: 'minecraft:red_dye', dur: 4, loop: true, parts: {
      RightArm: [[-40, 0, 0, 0, 0], [0, 0, 0, 0, 0], [20, 4, 2.4, 0, 0]], LeftArm: [[-40, 0, 0, 0, 0], z, [-20, 4, 2.4, PI, 0]], Head: [[-14, 8, 2.4, 0, 0], z, z], Body: [[-6, 5, 2.4, 0, 0], z, z] } },
    { id: 'regalo', name: 'Regalo', item: 'minecraft:chest', dur: 3.5, loop: true, parts: {
      RightArm: [[-80, 6, 1.2, 0, 0], [-20, 0, 0, 0, 0], z], LeftArm: [[-80, 6, 1.2, 0, 0], [20, 0, 0, 0, 0], z], Head: [[10, 4, 1.2, 0, 0], z, z], RightLeg: [[0, 10, 1.2, 0, 0], z, z], LeftLeg: [[0, 10, 1.2, PI, 0], z, z] } },
    { id: 'muneco', name: 'Muneco de nieve', item: 'minecraft:carrot', dur: 4, loop: true, parts: {
      RightArm: [z, z, [70, 6, 1, 0, 0]], LeftArm: [z, z, [-70, 6, 1, PI, 0]], Body: [z, z, [0, 7, 1, 0, 0]], Head: [z, z, [0, 10, 1, 0, 0]] } },
    { id: 'villancico', name: 'Villancico', item: 'minecraft:music_disc_cat', dur: 5, loop: true, parts: {
      RightArm: [[-95, 0, 0, 0, 0], [-40, 0, 0, 0, 0], z], LeftArm: [[-95, 0, 0, 0, 0], [40, 0, 0, 0, 0], z], Head: [[-10, 4, 0.8, 0, 0], z, [0, 8, 0.8, 0, 0]], Body: [z, z, [0, 3, 0.8, 0, 0]] } },
    { id: 'patinaje', name: 'Patinaje', item: 'minecraft:ice', dur: 4, loop: true, parts: {
      RightLeg: [[-8, 28, 1, 0, 0], z, [3, 0, 0, 0, 0]], LeftLeg: [[-8, 28, 1, PI, 0], z, [-3, 0, 0, 0, 0]], RightArm: [[0, 25, 1, PI, 0], z, [25, 0, 0, 0, 0]], LeftArm: [[0, 25, 1, 0, 0], z, [-25, 0, 0, 0, 0]], Body: [[12, 0, 0, 0, 0], [0, 10, 1, 0, 0], z] } },
    { id: 'trineo', name: 'Trineo', item: 'minecraft:lead', dur: 3, loop: true, parts: {
      RightArm: [[-85, 0, 0, 0, 0], [-10, 0, 0, 0, 0], z], LeftArm: [[-85, 0, 0, 0, 0], [10, 0, 0, 0, 0], z], Body: [[18, 4, 2, 0, 0], z, [0, 4, 1, 0, 0]], RightLeg: [[-70, 0, 0, 0, 0], z, z], LeftLeg: [[-70, 0, 0, 0, 0], z, z], Head: [[-10, 0, 0, 0, 0], z, z] } },
    // ---- Bailes de moda ----
    { id: 'cepillado', name: 'Cepillado', item: 'minecraft:brush', dur: 4, loop: true, parts: {
      RightArm: [[-10, 0, 0, 0, 0], [0, 0, 0, 0, 0], [45, 55, 3, 0, 0]], LeftArm: [[-10, 0, 0, 0, 0], z, [-45, 55, 3, 0, 0]], Body: [z, [0, 22, 3, 0, 0], [0, 10, 3, 0, 0]], RightLeg: [z, z, [0, 8, 3, 0, 0]], LeftLeg: [z, z, [0, 8, 3, 0, 0]], Head: [z, [0, 8, 3, PI, 0], z] } },
    { id: 'dab', name: 'Dab', item: 'minecraft:emerald', dur: 2.5, loop: false, parts: {
      RightArm: [[-130, 0, 0, 0, 0], [0, 0, 0, 0, 0], [40, 0, 0, 0, 0]], LeftArm: [[-100, 0, 0, 0, 0], [-60, 0, 0, 0, 0], z], Head: [[35, 0, 0, 0, 0], [-25, 0, 0, 0, 0], z], Body: [[8, 0, 0, 0, 0], z, z] } },
    { id: 'moonwalk', name: 'Moonwalk', item: 'minecraft:leather_boots', dur: 4, loop: true, parts: {
      RightLeg: [[0, 18, 1.4, 0, 0], z, z], LeftLeg: [[0, 18, 1.4, PI, 0], z, z], RightArm: [[0, 20, 1.4, PI, 0], z, [10, 0, 0, 0, 0]], LeftArm: [[0, 20, 1.4, 0, 0], z, [-10, 0, 0, 0, 0]], Body: [[-6, 3, 1.4, 0, 0], z, z] } },
    { id: 'breakdance', name: 'Breakdance', item: 'minecraft:firework_star', dur: 4, loop: true, parts: {
      Body: [[40, 0, 0, 0, 0], [0, 0, 0, 0, 420], z], RightLeg: [[-60, 25, 1.5, 0, 0], z, [20, 0, 0, 0, 0]], LeftLeg: [[-60, 25, 1.5, PI, 0], z, [-20, 0, 0, 0, 0]], RightArm: [z, z, [140, 0, 0, 0, 0]], LeftArm: [z, z, [-140, 0, 0, 0, 0]] } },
    { id: 'twist', name: 'Twist', item: 'minecraft:lever', dur: 4, loop: true, parts: {
      Body: [z, [0, 30, 2.5, 0, 0], z], RightLeg: [z, [0, 22, 2.5, PI, 0], z], LeftLeg: [z, [0, 22, 2.5, PI, 0], z], RightArm: [[-55, 0, 0, 0, 0], [0, 20, 2.5, 0, 0], [10, 0, 0, 0, 0]], LeftArm: [[-55, 0, 0, 0, 0], [0, 20, 2.5, 0, 0], [-10, 0, 0, 0, 0]] } },
    { id: 'pollito', name: 'Pollito', item: 'minecraft:egg', dur: 3.5, loop: true, parts: {
      RightArm: [z, z, [75, 30, 4, 0, 0]], LeftArm: [z, z, [-75, 30, 4, 0, 0]], Head: [[0, 8, 4, 0, 0], z, z], Body: [[10, 3, 4, 0, 0], z, z], RightLeg: [[0, 15, 2, 0, 0], z, z], LeftLeg: [[0, 15, 2, PI, 0], z, z] } },
    { id: 'zombi', name: 'Zombi', item: 'minecraft:rotten_flesh', dur: 4, loop: true, parts: {
      RightArm: [[-90, 6, 1.2, 0, 0], z, z], LeftArm: [[-90, 6, 1.2, PI, 0], z, z], Head: [[18, 0, 0, 0, 0], [0, 10, 0.6, 0, 0], [0, 6, 0.6, 1, 0]], Body: [[6, 0, 0, 0, 0], [0, 6, 1.2, 0, 0], z], RightLeg: [[0, 18, 1.2, 0, 0], z, z], LeftLeg: [[0, 18, 1.2, PI, 0], z, z] } },
    { id: 'hiphop', name: 'Hip hop', item: 'minecraft:music_disc_13', dur: 4, loop: true, parts: {
      RightArm: [[-30, 20, 2, 0, 0], z, [30, 14, 2, 0, 0]], LeftArm: [[-110, 8, 2, PI, 0], z, [-20, 0, 0, 0, 0]], Body: [[0, 8, 2, 0, 0], [0, 14, 1, 0, 0], [0, 6, 1, 0, 0]], Head: [[8, 8, 2, 0, 0], [0, 10, 1, PI, 0], z], RightLeg: [[0, 10, 2, 0, 0], z, [6, 0, 0, 0, 0]], LeftLeg: [[0, 10, 2, PI, 0], z, [-6, 0, 0, 0, 0]] } },
    { id: 'estrella', name: 'Salto estrella', item: 'minecraft:nether_star', dur: 3, loop: true, parts: {
      RightArm: [z, z, [95, 95, 1.5, 0, 0]], LeftArm: [z, z, [-95, 95, 1.5, 0, 0]], RightLeg: [z, z, [14, 14, 1.5, 0, 0]], LeftLeg: [z, z, [-14, 14, 1.5, 0, 0]], Head: [[-6, 6, 3, 0, 0], z, z] } },
    // ---- Troll con amigos ----
    { id: 'twerk', name: 'Twerk', item: 'minecraft:honey_bottle', dur: 4, loop: true, parts: {
      // Agachado, manos en las rodillas y la cadera rebotando rapido (estilo Lunar)
      Body: [[26, 8, 3.5, 0, 0], [0, 18, 3.5, 0, 0], [0, 6, 3.5, PI / 2, 0]], Head: [[-22, 4, 3.5, PI, 0], [0, 12, 0.5, 0, 0], z],
      RightArm: [[-44, 5, 3.5, 0, 0], z, [12, 0, 0, 0, 0]], LeftArm: [[-44, 5, 3.5, 0, 0], z, [-12, 0, 0, 0, 0]],
      RightLeg: [[-30, 16, 3.5, 0, 0], z, [10, 0, 0, 0, 0]], LeftLeg: [[-30, 16, 3.5, 0, 0], z, [-10, 0, 0, 0, 0]] } },
    // ---- Mas emotes ----
    { id: 'mono', name: 'Mono', item: 'minecraft:cocoa_beans', dur: 3.5, loop: true, parts: {
      RightArm: [[-30, 35, 2, 0, 0], z, [35, 12, 2, 0, 0]], LeftArm: [[-30, 35, 2, PI, 0], z, [-35, 12, 2, PI, 0]], Body: [[16, 5, 2, 0, 0], [0, 8, 1, 0, 0], z], Head: [[-10, 6, 2, 0, 0], z, z], RightLeg: [[-22, 22, 2, 0, 0], z, [10, 0, 0, 0, 0]], LeftLeg: [[-22, 22, 2, PI, 0], z, [-10, 0, 0, 0, 0]] } },
    { id: 'sumo', name: 'Sumo', item: 'minecraft:anvil', dur: 4, loop: true, parts: {
      RightLeg: [[-35, 35, 0.8, 0, 0], z, [14, 0, 0, 0, 0]], LeftLeg: [[-35, 35, 0.8, PI, 0], z, [-14, 0, 0, 0, 0]], RightArm: [[-50, 0, 0, 0, 0], z, [30, 0, 0, 0, 0]], LeftArm: [[-50, 0, 0, 0, 0], z, [-30, 0, 0, 0, 0]], Body: [z, z, [0, 6, 0.8, 0, 0]], Head: [[8, 0, 0, 0, 0], z, z] } },
    { id: 'boxeo', name: 'Boxeo', item: 'minecraft:leather', dur: 3, loop: true, parts: {
      RightArm: [[-85, 30, 3, 0, 0], [-12, 0, 0, 0, 0], z], LeftArm: [[-85, 30, 3, PI, 0], [12, 0, 0, 0, 0], z], Body: [[6, 0, 0, 0, 0], [0, 14, 1.5, 0, 0], z], Head: [[10, 0, 0, 0, 0], z, z], RightLeg: [[-8, 0, 0, 0, 0], z, [12, 0, 0, 0, 0]], LeftLeg: [[8, 0, 0, 0, 0], z, [-12, 0, 0, 0, 0]] } },
    { id: 'yoga', name: 'Yoga', item: 'minecraft:lily_pad', dur: 6, loop: true, parts: {
      RightArm: [z, z, [172, 3, 0.4, 0, 0]], LeftArm: [z, z, [-172, 3, 0.4, 0, 0]], Head: [[-6, 2, 0.4, 0, 0], z, z], RightLeg: [[-75, 0, 0, 0, 0], [-25, 0, 0, 0, 0], z], Body: [[0, 0, 0, 0, 0], z, [0, 2, 0.4, 0, 0]] } },
    { id: 'flexiones', name: 'Flexiones', item: 'minecraft:iron_chestplate', dur: 3, loop: true, parts: {
      Body: [[78, 7, 1, 0, 0], z, z], Head: [[-50, 4, 1, PI, 0], z, z], RightArm: [[6, 0, 0, 0, 0], z, [8, 0, 0, 0, 0]], LeftArm: [[6, 0, 0, 0, 0], z, [-8, 0, 0, 0, 0]], RightLeg: [[26, 6, 1, 0, 0], z, z], LeftLeg: [[26, 6, 1, 0, 0], z, z] } },
    { id: 'saltitos', name: 'Saltitos', item: 'minecraft:rabbit_foot', dur: 3, loop: true, parts: {
      RightArm: [[-20, 15, 3, 0, 0], z, [28, 22, 3, 0, 0]], LeftArm: [[-20, 15, 3, 0, 0], z, [-28, 22, 3, 0, 0]], RightLeg: [[0, 20, 3, 0, 0], z, z], LeftLeg: [[0, 20, 3, PI, 0], z, z], Head: [[0, 6, 3, 0, 0], z, z] } },
    { id: 'guitarra', name: 'Guitarra aerea', item: 'minecraft:jukebox', dur: 4, loop: true, parts: {
      LeftArm: [[-70, 0, 0, 0, 0], [24, 0, 0, 0, 0], z], RightArm: [[-55, 22, 4, 0, 0], [-18, 0, 0, 0, 0], z], Head: [[20, 22, 2, 0, 0], z, z], Body: [[10, 6, 2, 0, 0], z, z], RightLeg: [[-8, 0, 0, 0, 0], z, [10, 0, 0, 0, 0]], LeftLeg: [[10, 0, 0, 0, 0], z, [-10, 0, 0, 0, 0]] } },
    { id: 'reverencia', name: 'Reverencia', item: 'minecraft:book', dur: 3, loop: false, parts: {
      Body: [[0, 68, 0.1667, 0, 0], z, z], Head: [[0, 18, 0.1667, 0, 0], z, z], RightArm: [[0, -20, 0.1667, 0, 0], z, [10, 0, 0, 0, 0]], LeftArm: [[0, -20, 0.1667, 0, 0], z, [-10, 0, 0, 0, 0]] } },
    { id: 'llorar', name: 'Llorar', item: 'minecraft:water_bucket', dur: 4, loop: true, parts: {
      RightArm: [[-125, 4, 6, 0, 0], [-32, 0, 0, 0, 0], z], LeftArm: [[-125, 4, 6, PI, 0], [32, 0, 0, 0, 0], z], Head: [[26, 4, 6, 0, 0], z, z], Body: [[10, 3, 6, 0, 0], z, z] } },
    { id: 'enojado', name: 'Enojado', item: 'minecraft:tnt', dur: 3, loop: true, parts: {
      RightArm: [[-25, 0, 0, 0, 0], z, [75, 12, 6, 0, 0]], LeftArm: [[-25, 0, 0, 0, 0], z, [-75, 12, 6, PI, 0]], Body: [[8, 0, 0, 0, 0], [0, 6, 6, 0, 0], z], Head: [[22, 3, 6, 0, 0], [0, 5, 6, 0, 0], z], RightLeg: [z, z, [8, 0, 0, 0, 0]], LeftLeg: [z, z, [-8, 0, 0, 0, 0]] } },
    { id: 'dormir', name: 'Dormir de pie', item: 'minecraft:white_bed', dur: 6, loop: true, parts: {
      Head: [[32, 3, 0.4, 0, 0], z, [0, 4, 0.4, 0, 0]], Body: [[8, 3, 0.4, 0, 0], z, z], RightArm: [[-6, 3, 0.4, 0, 0], z, [6, 0, 0, 0, 0]], LeftArm: [[-6, 3, 0.4, 0, 0], z, [-6, 0, 0, 0, 0]] } },
    { id: 'correr', name: 'Correr en sitio', item: 'minecraft:leather_boots', dur: 3, loop: true, parts: {
      RightLeg: [[0, 55, 3, 0, 0], z, z], LeftLeg: [[0, 55, 3, PI, 0], z, z], RightArm: [[-30, 50, 3, PI, 0], z, [6, 0, 0, 0, 0]], LeftArm: [[-30, 50, 3, 0, 0], z, [-6, 0, 0, 0, 0]], Body: [[10, 0, 0, 0, 0], [0, 5, 3, 0, 0], z], Head: [[-6, 0, 0, 0, 0], z, z] } },
    { id: 'macarena', name: 'Macarena', item: 'minecraft:music_disc_pigstep', dur: 5, loop: true, parts: {
      RightArm: [[-80, 8, 1, 0, 0], [-10, 0, 0, 0, 0], [30, 40, 1, 0, 0]], LeftArm: [[-80, 8, 1, 1.57, 0], [10, 0, 0, 0, 0], [-30, 40, 1, 1.57, 0]], Body: [z, [0, 16, 2, 0, 0], [0, 4, 2, PI, 0]], Head: [[0, 6, 2, 0, 0], [0, 10, 2, 0, 0], [0, 8, 1, 0, 0]], RightLeg: [z, z, [8, 5, 2, 0, 0]], LeftLeg: [z, z, [-8, 5, 2, 0, 0]] } },
    { id: 'floss', name: 'Floss', item: 'minecraft:string', dur: 4, loop: true, parts: {
      RightArm: [[-40, 0, 0, 0, 0], z, [10, 55, 2.5, 0, 0]], LeftArm: [[-40, 0, 0, 0, 0], z, [10, 55, 2.5, 0, 0]], Body: [z, z, [0, 14, 2.5, PI, 0]], RightLeg: [z, z, [0, 8, 2.5, PI, 0]], LeftLeg: [z, z, [0, 8, 2.5, PI, 0]], Head: [z, z, [0, 6, 2.5, PI, 0]] } },
    { id: 'gangnam', name: 'Estilo caballo', item: 'minecraft:saddle', dur: 4, loop: true, parts: {
      RightArm: [[-105, 10, 3, 0, 0], [0, 0, 0, 0, 0], [22, 20, 3, 0, 0]], LeftArm: [[-105, 10, 3, PI, 0], z, [-22, 20, 3, PI, 0]], RightLeg: [[-18, 20, 3, 0, 0], z, [10, 0, 0, 0, 0]], LeftLeg: [[-18, 20, 3, PI, 0], z, [-10, 0, 0, 0, 0]], Body: [[8, 4, 3, 0, 0], z, z], Head: [[-4, 4, 3, 0, 0], z, z] } },
    { id: 'conga', name: 'Conga', item: 'minecraft:note_block', dur: 4, loop: true, parts: {
      RightLeg: [[-20, 34, 1.5, 0, 0], z, [6, 0, 0, 0, 0]], LeftLeg: [[-20, 34, 1.5, PI, 0], z, [-6, 0, 0, 0, 0]], RightArm: [[-10, 0, 0, 0, 0], z, [25, 8, 3, 0, 0]], LeftArm: [[-10, 0, 0, 0, 0], z, [-25, 8, 3, 0, 0]], Body: [z, [0, 8, 1.5, 0, 0], [0, 4, 3, 0, 0]], Head: [z, z, [0, 5, 3, 0, 0]] } },
    { id: 'espadachin', name: 'Espadachin', item: 'minecraft:diamond_sword', dur: 3.5, loop: true, parts: {
      RightArm: [[-100, 35, 2.5, 0, 0], [-15, 0, 0, 0, 0], z], LeftArm: [[-20, 0, 0, 0, 0], z, [-40, 0, 0, 0, 0]], Body: [z, [0, 16, 2.5, 0, 0], z], RightLeg: [[-14, 0, 0, 0, 0], z, [14, 0, 0, 0, 0]], LeftLeg: [[10, 0, 0, 0, 0], z, [-14, 0, 0, 0, 0]], Head: [z, [0, -8, 2.5, 0, 0], z] } },
    { id: 'apuntar', name: 'Apuntar', item: 'minecraft:crossbow', dur: 3, loop: true, parts: {
      RightArm: [[-92, 3, 3, 0, 0], [-8, 0, 0, 0, 0], z], LeftArm: [[-92, 3, 3, 0, 0], [8, 0, 0, 0, 0], z], Body: [[-4, 3, 3, PI, 0], z, z], Head: [[2, 0, 0, 0, 0], z, z] } },
    { id: 'selfie', name: 'Selfie', item: 'minecraft:spyglass', dur: 3, loop: true, parts: {
      RightArm: [[-118, 3, 1, 0, 0], [-38, 0, 0, 0, 0], z], Head: [[0, 0, 0, 0, 0], [0, 0, 0, 0, 0], [10, 3, 1, 0, 0]], Body: [z, [0, 5, 1, 0, 0], z], LeftArm: [z, z, [-14, 0, 0, 0, 0]] } },
    { id: 'beso', name: 'Beso volado', item: 'minecraft:pink_dye', dur: 3, loop: false, parts: {
      RightArm: [[-150, 40, 0.3333, 0, 0], [-10, 0, 0, 0, 0], z], Head: [[-8, 10, 0.3333, 0, 0], z, [0, 6, 0.3333, 0, 0]], Body: [[0, 4, 0.1667, 0, 0], z, z] } },
    { id: 'corazon-manos', name: 'Corazon con las manos', item: 'minecraft:heart_of_the_sea', dur: 4, loop: true, parts: {
      RightArm: [[-145, 4, 1.5, 0, 0], [-28, 0, 0, 0, 0], [20, 0, 0, 0, 0]], LeftArm: [[-145, 4, 1.5, 0, 0], [28, 0, 0, 0, 0], [-20, 0, 0, 0, 0]], Head: [[-4, 3, 1.5, 0, 0], z, [0, 5, 0.75, 0, 0]], Body: [z, z, [0, 3, 0.75, 0, 0]] } },
    { id: 'facepalm', name: 'Facepalm', item: 'minecraft:clay_ball', dur: 3, loop: false, parts: {
      RightArm: [[-130, 0, 0, 0, 0], [-20, 0, 0, 0, 0], z], Head: [[24, 3, 1, 0, 0], z, z], Body: [[6, 0, 0, 0, 0], z, z] } },
    { id: 'ballet', name: 'Ballet', item: 'minecraft:pink_tulip', dur: 4, loop: true, parts: {
      Body: [z, [0, 0, 0, 0, 320], z], RightArm: [z, z, [152, 6, 1, 0, 0]], LeftArm: [z, z, [-152, 6, 1, PI, 0]], Head: [[-4, 0, 0, 0, 0], z, [0, 5, 1, 0, 0]], RightLeg: [[-8, 0, 0, 0, 0], z, z], LeftLeg: [[-4, 0, 0, 0, 0], z, [-18, 0, 0, 0, 0]] } },
    { id: 'nadar', name: 'Nadar', item: 'minecraft:nautilus_shell', dur: 4, loop: true, parts: {
      Body: [[66, 0, 0, 0, 0], z, [0, 6, 1.2, 0, 0]], Head: [[-50, 6, 1.2, PI, 0], [0, 20, 0.6, 0, 0], z], RightArm: [[0, 0, 0, 0, 300], z, z], LeftArm: [[180, 0, 0, 0, 300], z, z], RightLeg: [[22, 16, 3, 0, 0], z, z], LeftLeg: [[22, 16, 3, PI, 0], z, z] } },
    { id: 'gol', name: 'Gol', item: 'minecraft:slime_ball', dur: 3, loop: true, parts: {
      RightArm: [z, z, [100, 10, 3, 0, 0]], LeftArm: [z, z, [-100, 10, 3, 0, 0]], Head: [[-18, 6, 3, 0, 0], z, z], Body: [[-8, 0, 0, 0, 0], z, z], RightLeg: [[0, 30, 3, 0, 0], z, z], LeftLeg: [[0, 30, 3, PI, 0], z, z] } },
    { id: 'superman', name: 'Superman', item: 'minecraft:elytra', dur: 4, loop: true, parts: {
      Body: [[80, 4, 1, 0, 0], z, z], Head: [[-60, 3, 1, PI, 0], z, z], RightArm: [[-168, 4, 1, 0, 0], z, [6, 0, 0, 0, 0]], LeftArm: [[-168, 4, 1, 0, 0], z, [-6, 0, 0, 0, 0]], RightLeg: [[18, 5, 1, 0, 0], z, [4, 0, 0, 0, 0]], LeftLeg: [[18, 5, 1, 0, 0], z, [-4, 0, 0, 0, 0]] } },
    // ---- Virales ----
    { id: 'sesenta-siete', name: '67', item: 'minecraft:clock', dur: 3, loop: true, parts: {
      RightArm: [[-78, 26, 2.7, 0, 0], [0, -8, 0, 0, 0], [-8, 0, 0, 0, 0]], LeftArm: [[-78, 26, 2.7, PI, 0], [0, 8, 0, 0, 0], [8, 0, 0, 0, 0]],
      Body: [[3, 0, 0, 0, 0], [0, 4, 1.35, 0, 0], z], Head: [[-4, 3, 2.7, 0, 0], [0, 6, 1.35, 0, 0], z], RightLeg: [[-6, 6, 2.7, PI, 0], z, z], LeftLeg: [[-6, 6, 2.7, 0, 0], z, z] } },
    { id: 'scooba', name: 'Scubbaaa', item: 'minecraft:heart_of_the_sea', dur: 4, loop: true, parts: {
      RightArm: [[-150, 3, 3, 0, 0], [0, 0, 0, 0, 0], [-22, 0, 0, 0, 0]], LeftArm: [[-92, 4, 2, 0, 0], [0, 38, 2, 0, 0], [8, 0, 0, 0, 0]],
      Head: [[-8, 0, 0, 0, 0], [0, 4, 1, 0, 0], [-6, 0, 0, 0, 0]], Body: [[4, 2, 2, 0, 0], z, z],
      RightLeg: [[-10, 3, 2, 0, 0], z, [8, 10, 2, 0, 0]], LeftLeg: [[-10, 3, 2, 0, 0], z, [-8, -10, 2, 0, 0]] } },
    { id: 'jamal', name: 'Jamal Dance', item: 'minecraft:music_disc_chirp', dur: 4.4444, loop: true, parts: {
      // Passinho do Jamal: el brazo que sube queda doblado con el antebrazo cruzando el pecho hasta el hombro contrario
      // (el modelo de Minecraft no dobla codos: se imita subiendo el brazo y girandolo hacia dentro), el otro baja pegado al costado;
      // el torso gira hacia el brazo que cruza y los pies hacen tap-tap-paso con la rodilla hacia dentro y rebote.
      RightArm: [[-62, -40, 0.9, 0, 0], [0, -24, 0.9, 0, 0], [0, -40, 0.9, 0, 0]], LeftArm: [[-62, 40, 0.9, 0, 0], [0, -24, 0.9, 0, 0], [0, -40, 0.9, 0, 0]],
      Body: [[6, 3, 2.7, 0, 0], [0, 22, 0.9, 0, 0], [0, 3, 0.9, PI / 2, 0]], Head: [[3, 6, 1.8, 0, 0], [0, -12, 0.9, 0, 0], [0, 4, 0.9, PI, 0]],
      RightLeg: [[-4, 12, 1.8, 0, 0], [0, 20, 0.9, 0, 0], [3, 7, 2.7, 0, 0]], LeftLeg: [[-4, 12, 1.8, PI, 0], [0, 20, 0.9, PI, 0], [-3, 7, 2.7, PI, 0]] } },
    { id: 'penguin', name: 'Baile de Club Penguin', item: 'minecraft:packed_ice', dur: 2.4, loop: true, parts: {
      RightArm: [z, z, [78, 14, 2.5, 0, 0]], LeftArm: [z, z, [-78, 14, 2.5, PI, 0]],
      Body: [[0, 0, 0, 0, 0], [0, 7, 1.25, 0, 0], [0, 5, 1.25, 0, 0]], Head: [[8, 4, 2.5, 0, 0], [0, -9, 1.25, 0, 0], [0, -6, 1.25, 0, 0]],
      RightLeg: [[-8, 14, 2.5, 0, 0], z, [4, 0, 0, 0, 0]], LeftLeg: [[-8, 14, 2.5, PI, 0], z, [-4, 0, 0, 0, 0]] } },
    // ---- Bote (dic 2026): en el juego lo hace el Bonth Mod (saca el bote de Minecraft, salta, se sienta y se conduce con W/S).
    //      Estas pistas son solo la pose sentada para la vista previa del launcher.
    { id: 'bote', name: 'Bote', item: 'minecraft:oak_boat', dur: 3, loop: true, tr: { en: { name: 'Boat ride' }, pt: { name: 'Barco' } }, parts: {
      RightLeg: [[-81, 0, 0, 0, 0], [18, 0, 0, 0, 0], [4.5, 0, 0, 0, 0]], LeftLeg: [[-81, 0, 0, 0, 0], [-18, 0, 0, 0, 0], [-4.5, 0, 0, 0, 0]],
      RightArm: [[-36, 4, 0.5, 0, 0], z, z], LeftArm: [[-36, 4, 0.5, 0, 0], z, z], Head: [[0, 2, 0.5, 0.8, 0], z, z] },
      // Solo para las vistas previas (launcher y web): un bote de roble con las medidas del de Minecraft y sus remos.
      // En el juego se dibuja el modelo y la textura de verdad de Minecraft.
      prop: (() => {
        const W = '#a07a48', F = '#8b6b40', R = '#7a5b33', O = '#6e5130', y = 7.7, c = (from, to, color) => ({ part: 'Body', from, to, color });
        return [
          c([-8.5, y, -14.9], [8.5, y + 3.2, 14.9], F),
          c([8.5, y + 3.2, -14.9], [10.7, y + 9.6, 14.9], W), c([-10.7, y + 3.2, -14.9], [-8.5, y + 9.6, 14.9], W),
          c([-10.7, y + 3.2, 14.9], [10.7, y + 9.6, 17.1], W), c([-10.7, y + 3.2, -17.1], [10.7, y + 9.6, -14.9], W),
          c([10.7, y + 6.2, -14.9], [10.8, y + 6.6, 14.9], R), c([-10.8, y + 6.2, -14.9], [-10.7, y + 6.6, 14.9], R),
          c([-10.7, y + 6.2, 17.1], [10.7, y + 6.6, 17.2], R), c([-10.7, y + 6.2, -17.2], [10.7, y + 6.6, -17.1], R),
          c([11.0, y + 8.6, -7], [12.2, y + 9.8, 11], O), c([10.8, y + 6.4, 11], [12.4, y + 11.4, 17.5], O),
          c([-12.2, y + 8.6, -7], [-11.0, y + 9.8, 11], O), c([-12.4, y + 6.4, 11], [-10.8, y + 11.4, 17.5], O)
        ];
      })() },
  ];
  const api = { EMOTES };
  if (typeof module !== 'undefined' && module.exports) module.exports = api; else root.BonthEmotes = api;
})(typeof window !== 'undefined' ? window : globalThis);
