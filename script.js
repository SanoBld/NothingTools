// Nothing Tools site: language (EN / FR), theme, and elements that come in on scroll.

const FR = {
  nav_tools: 'Outils', nav_design: 'Design',
  eyebrow: 'Android · gratuit · open source',
  lead: 'Tous les outils que votre téléphone cache, dans une seule app. Dessinée comme Nothing dessine : noir, blanc, un point rouge et la matrice de points.',
  download: "Télécharger l'APK", releases: 'Toutes les versions',
  req: 'Android 8.0 ou plus récent. Pensée pour les téléphones Nothing, marche sur tous les téléphones.',
  tools_title: 'Tous les outils, un seul accueil',
  tools_sub: "Chaque outil est un widget de l'accueil avec sa valeur en direct. Touchez-le pour ouvrir l'outil complet.",
  t_compass: 'Boussole', d_compass: "Nord magnétique ou géographique, un cadran sur tout l'écran et une vibration tous les 30°.",
  t_level: 'Niveau', d_level: "À plat ou sur la tranche. La bulle glisse et devient blanche avec une vibration quand c'est droit.",
  t_torch: 'Lampe torche', d_torch: "Allumée depuis l'accueil, avec les niveaux de luminosité de votre téléphone (Android 13+).",
  t_ruler: 'Règle', d_ruler: "En taille réelle sur le bord de l'écran, en centimètres ou en pouces.",
  t_sound: 'Sonomètre', d_sound: "Un niveau approximatif en dB, avec maximum et moyenne. Rien n'est enregistré.",
  t_light: 'Luxmètre', d_light: 'La lumière en lux, une jauge à points et le min / max.',
  t_location: 'Localisation', d_location: 'Coordonnées, altitude, vitesse et satellites, sans services Google.',
  t_sensors: 'Capteurs', d_sensors: 'Tous les capteurs du téléphone, une recherche et un graphique en direct pour chacun.',
  t_device: 'À propos du téléphone', d_device: 'Cœurs du processeur en direct, températures, écran, réseau, connectivité, appareils photo, codecs, mémoire et batterie.',
  d_glyph: 'Sur les téléphones Nothing, les lumières Glyph du dos comme seconde lampe : allumées ou en respiration.',
  t_haptics: 'Vibrations', d_haptics: 'Un léger tic tous les 15°, un double coup fort sur le nord, un coup ferme quand c\'est à niveau.',
  t_lang: 'English · Français', d_lang: 'Langue au choix dans les paramètres, thème clair ou sombre.',
  design_title: 'Construite sur le design Nothing',
  p1: 'Pages noires ou gris clair, cartes en #1C1C1C, un seul rouge. Pas de choix de couleur : Nothing ne fait pas ça.',
  p2: 'NType 82 pour les titres, Ndot 55 pour les valeurs, des widgets ronds, carrés et en pilule comme dans Nothing OS.',
  p3: "Les capteurs ne tournent que quand vous les regardez. Pas de pub, pas de pistage, pas d'accès à Internet.",
  licence: 'Logiciel libre sous licence GPL-3.0.',
  disclaimer: "Nothing Tools est une app indépendante. Elle n'est ni conçue par Nothing Technology, ni affiliée à la marque.",
};

const root = document.documentElement;
const nodes = [...document.querySelectorAll('[data-i18n]')];
const EN = Object.fromEntries(nodes.map(n => [n.dataset.i18n, n.textContent]));

function setLang(lang) {
  root.lang = lang;
  nodes.forEach(n => { n.textContent = (lang === 'fr' ? FR : EN)[n.dataset.i18n] ?? n.textContent; });
  document.getElementById('lang').textContent = lang === 'fr' ? 'EN' : 'FR';
  try { localStorage.setItem('nt-lang', lang); } catch (e) {}
}

function setTheme(theme) {
  root.dataset.theme = theme;
  document.querySelector('meta[name="theme-color"]').content = theme === 'dark' ? '#000000' : '#F2F2F2';
  try { localStorage.setItem('nt-theme', theme); } catch (e) {}
}

document.getElementById('lang').addEventListener('click', () => setLang(root.lang === 'fr' ? 'en' : 'fr'));
document.getElementById('theme').addEventListener('click', () => setTheme(root.dataset.theme === 'dark' ? 'light' : 'dark'));
setLang(root.lang === 'fr' ? 'fr' : 'en');
setTheme(root.dataset.theme || 'dark');

// Reveal on scroll
const io = new IntersectionObserver(entries => entries.forEach(e => {
  if (e.isIntersecting) { e.target.classList.add('in'); io.unobserve(e.target); }
}), { threshold: 0.12 });
document.querySelectorAll('.card, .section-title, .section-sub, .strip .phone').forEach((el, i) => {
  el.classList.add('reveal');
  el.style.transitionDelay = `${(i % 3) * 70}ms`;
  io.observe(el);
});
