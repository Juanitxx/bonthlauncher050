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
  ];
  const api = { EMOTES };
  if (typeof module !== 'undefined' && module.exports) module.exports = api; else root.BonthEmotes = api;
})(typeof window !== 'undefined' ? window : globalThis);
