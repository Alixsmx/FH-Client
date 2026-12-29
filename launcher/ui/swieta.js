// Świąteczny wygląd: grudzień ze śniegiem, od 31 grudnia do 1 stycznia 20:00 fajerwerki, potem wszystko samo wraca do normy. Te same daty ma Swieta.java.
function okres(t = new Date()) { const m = t.getMonth(), d = t.getDate(); if (m === 11) return d === 31 ? 'nowyrok' : 'swieta'; return m === 0 && d === 1 && t.getHours() < 20 ? 'nowyrok' : ''; }
const nowyRok = (t = new Date()) => t.getFullYear() + (t.getMonth() === 11 ? 1 : 0);
if (typeof module !== 'undefined') module.exports = { okres, nowyRok };
