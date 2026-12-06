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
      Head: [z, [0, 28, 0.5, 0, 0], z] } }
  ];
  const api = { EMOTES };
  if (typeof module !== 'undefined' && module.exports) module.exports = api; else root.BonthEmotes = api;
})(typeof window !== 'undefined' ? window : globalThis);
