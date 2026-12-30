// Gotowe zestawy modów: jedno kliknięcie zaznacza całość. Nazwy to adresy projektów na Modrincie, test/zgodne.js pilnuje, że istnieją.
const ZESTAWY = [
  ['PvP', 'sword', 'Podgląd shulkerów, głowy na czacie, lepszy ping i zoom', ['appleskin', 'shulkerboxtooltip', 'mouse-tweaks', 'chat-heads', 'better-ping-display-fabric', 'zoomify', 'not-enough-animations']],
  ['Survival', 'carrot', 'Przepisy, minimapa, co trzymasz i co widzisz', ['jei', 'jade', 'appleskin', 'xaeros-minimap', 'xaeros-world-map', 'mouse-tweaks', 'shulkerboxtooltip', 'inventory-profiles-next', 'clumps']],
  ['Budowanie', 'hammer', 'Schematy, WorldEdit i pomoc przy stawianiu', ['litematica', 'malilib', 'minihud', 'tweakeroo', 'item-scroller', 'worldedit']],
  ['Piękny świat', 'sparkle', 'Shadery, liście, efekty i ruszająca się postać', ['iris', 'distanthorizons', 'continuity', 'lambdynamiclights', '3dskinlayers', 'wavey-capes', 'not-enough-animations', 'fallingleaves', 'visuality', 'make_bubbles_pop']],
  ['Dźwięk', 'bell', 'Echo w jaskiniach, kroki i odgłosy natury', ['sound-physics-remastered', 'ambientsounds', 'presence-footsteps', 'simple-voice-chat']],
  ['Nowy świat', 'mountains', 'Ogromne góry, nowe wioski, lochy i Nether', ['terralith', 'tectonic', 'nullscape', 'structory', 'towns-and-towers', 'dungeons-and-taverns', 'yungs-better-dungeons', 'yungs-better-strongholds']],
  ['Ze znajomymi', 'chat-circle', 'Rozmowa głosowa, emotki i głowy na czacie', ['simple-voice-chat', 'emotecraft', 'chat-heads', 'carry-on', 'universal-graves']],
];
if (typeof module !== 'undefined') module.exports = ZESTAWY;
