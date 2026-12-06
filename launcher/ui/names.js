// Nombres de cosmeticos, emotes y categorias traducidos (es -> en, pt). Lo que no esta aqui se muestra tal cual.
(function (root) {
  const T = {
    'Sombrero de copa': ['Top hat', 'Cartola'], 'Corona': ['Crown', 'Coroa'], 'Sombrero de hongo': ['Mushroom hat', 'Chapéu de cogumelo'], 'Gorra Bonth': ['Bonth cap', 'Boné Bonth'], 'Gorro navideno': ['Christmas hat', 'Gorro de Natal'],
    'Orejas de gato': ['Cat ears', 'Orelhas de gato'], 'Orejas de conejo': ['Bunny ears', 'Orelhas de coelho'], 'Cuernos': ['Horns', 'Chifres'], 'Halo': ['Halo', 'Auréola'], 'Bandana': ['Bandana', 'Bandana'],
    'Gafas de sol': ['Sunglasses', 'Óculos de sol'], 'Gafas neon': ['Neon glasses', 'Óculos neon'], 'Bigote': ['Mustache', 'Bigode'], 'Mascara': ['Mask', 'Máscara'],
    'Alas blancas': ['White wings', 'Asas brancas'], 'Alas rojas': ['Red wings', 'Asas vermelhas'], 'Alas de demonio': ['Demon wings', 'Asas de demônio'], 'Alas de mariposa': ['Butterfly wings', 'Asas de borboleta'],
    'Capa roja': ['Red cape', 'Capa vermelha'], 'Capa negra': ['Black cape', 'Capa preta'], 'Mochila': ['Backpack', 'Mochila'], 'Cola de zorro': ['Fox tail', 'Cauda de raposa'],
    'Capa real azul': ['Royal blue cape', 'Capa real azul'], 'Capa del vacio': ['Void cape', 'Capa do vazio'], 'Capa dorada': ['Golden cape', 'Capa dourada'], 'Capa del bosque': ['Forest cape', 'Capa da floresta'],
    'Capa de hielo': ['Ice cape', 'Capa de gelo'], 'Capa de fuego': ['Fire cape', 'Capa de fogo'], 'Capa de sombra': ['Shadow cape', 'Capa de sombra'], 'Capa imperial': ['Imperial cape', 'Capa imperial'], 'Sombrero de bruja': ['Witch hat', 'Chapéu de bruxa'], 'Sombrero pirata': ['Pirate hat', 'Chapéu de pirata'], 'Corona de flores': ['Flower crown', 'Coroa de flores'], 'Mohicano': ['Mohawk', 'Moicano'], 'Diamante flotante': ['Floating diamond', 'Diamante flutuante'], 'Cinta ninja': ['Ninja headband', 'Faixa ninja'], 'Gafas 3D': ['3D glasses', 'Óculos 3D'], 'Cicatriz': ['Scar', 'Cicatriz'], 'Pico de pato': ['Duck bill', 'Bico de pato'], 'Katana': ['Katana', 'Katana'], 'Carcaj': ['Quiver', 'Aljava'], 'Alas de dragon': ['Dragon wings', 'Asas de dragão'], 'Alas neon': ['Neon wings', 'Asas neon'], 'Guantes de diamante': ['Diamond gloves', 'Luvas de diamante'], 'Botas doradas': ['Golden boots', 'Botas douradas'], 'Botas cyber': ['Cyber boots', 'Botas cyber'], 'Capa galaxia': ['Galaxy cape', 'Capa galáxia'], 'Capa arcoiris': ['Rainbow cape', 'Capa arco-íris'], 'Capa esmeralda': ['Emerald cape', 'Capa esmeralda'], 'Capa sakura': ['Sakura cape', 'Capa sakura'], 'Capa rosa': ['Pink cape', 'Capa rosa'], 'Capa neon': ['Neon cape', 'Capa neon'],
    'Guantes rojos': ['Red gloves', 'Luvas vermelhas'], 'Guantes dorados': ['Golden gloves', 'Luvas douradas'], 'Guantes tacticos': ['Tactical gloves', 'Luvas táticas'], 'Guantes neon': ['Neon gloves', 'Luvas neon'],
    'Zapatillas': ['Sneakers', 'Tênis'], 'Botas negras': ['Black boots', 'Botas pretas'], 'Zapatillas neon': ['Neon sneakers', 'Tênis neon'], 'Botas rosas': ['Pink boots', 'Botas rosa'],
    'Casco espacial': ['Space helmet', 'Capacete espacial'], 'Casco vikingo': ['Viking helmet', 'Capacete viking'], 'Gorro de chef': ['Chef hat', 'Chapéu de chef'], 'Audifonos': ['Headphones', 'Fones de ouvido'],
    'Estrella flotante': ['Floating star', 'Estrela flutuante'], 'Monoculo': ['Monocle', 'Monóculo'], 'Barba': ['Beard', 'Barba'], 'Antifaz': ['Eye mask', 'Máscara de olhos'],
    'Alas de angel': ['Angel wings', 'Asas de anjo'], 'Jetpack': ['Jetpack', 'Jetpack'], 'Escudo a la espalda': ['Back shield', 'Escudo nas costas'], 'Cola de demonio': ['Demon tail', 'Cauda de demônio'],
    'Guantes de hielo': ['Ice gloves', 'Luvas de gelo'], 'Botas de fuego': ['Fire boots', 'Botas de fogo'],
    'Aura de magia': ['Magic aura', 'Aura de magia'], 'Aura de fuego': ['Fire aura', 'Aura de fogo'], 'Aura de almas': ['Soul aura', 'Aura de almas'], 'Aura de luz': ['Light aura', 'Aura de luz'],
    'Corazones': ['Hearts', 'Corações'], 'Nieve': ['Snow', 'Neve'], 'Notas': ['Notes', 'Notas'],
    'Saludo': ['Wave', 'Aceno'], 'Baile': ['Dance', 'Dança'], 'Aplaudir': ['Clap', 'Aplaudir'], 'Musculos': ['Flex', 'Músculos'], 'Giro': ['Spin', 'Giro'], 'Pensar': ['Think', 'Pensar'],
    'Saludo militar': ['Salute', 'Continência'], 'Celebrar': ['Celebrate', 'Comemorar'], 'Patada': ['Kick', 'Chute'], 'Robot': ['Robot', 'Robô'], 'Vuelo': ['Flight', 'Voo'], 'Victoria': ['Victory', 'Vitória'],
    'Karate': ['Karate', 'Karatê'], 'Ola': ['Wave (crowd)', 'Ola'], 'Cansado': ['Tired', 'Cansado'], 'Corazon': ['Heart', 'Coração'], 'Mareado': ['Dizzy', 'Tonto'], 'Sentadilla': ['Squat', 'Agachamento'],
    'Disco': ['Disco', 'Disco'], 'Frio': ['Cold', 'Frio'],
    'Cabeza': ['Head', 'Cabeça'], 'Rostro': ['Face', 'Rosto'], 'Espalda': ['Back', 'Costas'], 'Capas': ['Capes', 'Capas'], 'Guantes': ['Gloves', 'Luvas'], 'Zapatos': ['Shoes', 'Sapatos'], 'Auras': ['Auras', 'Auras'],
    'Cosmetico': ['Cosmetic', 'Cosmético']
  };
  const idx = () => { const l = root.I18N ? root.I18N.lang : 'es'; return l === 'en' ? 0 : l === 'pt' ? 1 : -1; };
  root.TN = (name, tr) => { const i = idx(); if (i < 0) return name; const l = root.I18N.lang; if (tr && tr[l] && tr[l].name) return tr[l].name; const r = T[name]; return r ? r[i] : name; };
})(window);
