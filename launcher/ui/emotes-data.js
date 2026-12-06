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
      RightArm: [[-70, 0, 0, 0, 0], [-35, 0, 0, 0, 0], z], LeftArm: [[-70, 0, 0, 0, 0], [35, 0, 0, 0, 0], z], Head: [[10, 2, 8, 0, 0], [0, 3, 8, 0, 0], z], Body: [[8, 0, 0, 0, 0], [0, 2, 8, 0, 0], z] } }
  ];
  const api = { EMOTES };
  if (typeof module !== 'undefined' && module.exports) module.exports = api; else root.BonthEmotes = api;
})(typeof window !== 'undefined' ? window : globalThis);
