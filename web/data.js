/* Catalogue complet Savoir (synchronisé avec CourseSeedData.kt) */
window.SAVOIR_DATA = {
  covers: {
    tech: "./assets/img_course_tech.jpg",
    science: "./assets/img_course_science.jpg",
    design: "./assets/img_course_design.jpg",
    humanities: "./assets/img_course_humanities.jpg"
  },
  courses: [
    {
      id: "info_pentest",
      title: "Pentesting & Audit de Sécurité",
      subtitle: "Méthodologie légale, OWASP Top 10 et rapports d’audit",
      description: "Apprenez à mener un test d’intrusion autorisé de bout en bout : cadrage contractuel, reconnaissance passive, détection des vulnérabilités web courantes et rédaction de recommandations de correction.",
      category: "Informatique",
      subSection: "Pentesting",
      level: "Intermédiaire",
      instructor: "Pr. Youssef Kaba",
      durationMinutes: 54,
      coverKey: "tech",
      sizeMb: 15.8,
      rating: 4.9,
      format: "video",
      mediaUrl: "https://owasp.org/www-project-top-ten/",
      defaultDownloaded: true,
      defaultBookmarked: true
    },
    {
      id: "info_kotlin",
      title: "Programmation Android & Kotlin",
      subtitle: "Architecture moderne, coroutines et interfaces Compose",
      description: "Maîtrisez la programmation Kotlin orientée objet et fonctionnelle pour concevoir des applications Android fluides, fiables et prêtes pour la production.",
      category: "Informatique",
      subSection: "Programmation",
      level: "Intermédiaire",
      instructor: "Pr. Samuel Ndiaye",
      durationMinutes: 48,
      coverKey: "tech",
      sizeMb: 14.6,
      rating: 4.9,
      format: "video",
      mediaUrl: "https://developer.android.com/kotlin",
      defaultDownloaded: true,
      defaultBookmarked: false
    },
    {
      id: "info_ethical",
      title: "Hacking Éthique & Défense",
      subtitle: "Déontologie, durcissement système et posture Blue Team",
      description: "Comprenez le rôle du hacker éthique : cadre juridique, protection des données personnelles, sécurisation des comptes et stratégies de défense en profondeur pour protéger les organisations.",
      category: "Informatique",
      subSection: "Hacking éthique",
      level: "Débutant",
      instructor: "Dr. Fatou Sow",
      durationMinutes: 42,
      coverKey: "tech",
      sizeMb: 9.8,
      rating: 4.8,
      format: "audio_group",
      mediaUrl: "https://www.cybermalveillance.gouv.fr/",
      defaultDownloaded: false,
      defaultBookmarked: false
    },
    {
      id: "info_algo",
      title: "Intelligence Artificielle & Algorithmes",
      subtitle: "Structures de données, complexité et machine learning",
      description: "Des tables de hachage aux réseaux de neurones, comprenez comment structurer des algorithmes efficaces et entraîner vos premiers modèles prédictifs.",
      category: "Informatique",
      subSection: "Autres",
      level: "Avancé",
      instructor: "Dr. Aïcha Benali",
      durationMinutes: 52,
      coverKey: "tech",
      sizeMb: 11.2,
      rating: 4.8,
      format: "audio_group",
      mediaUrl: "https://fr.wikipedia.org/wiki/Intelligence_artificielle",
      defaultDownloaded: false,
      defaultBookmarked: false
    },
    {
      id: "info_linux",
      title: "Réseaux, Linux & Administration",
      subtitle: "TCP/IP, lignes de commande et pare-feu",
      description: "Apprenez à administrer un serveur Linux en sécurité, diagnostiquer une panne réseau avec TCP/IP et appliquer les bonnes pratiques de gestion des droits.",
      category: "Informatique",
      subSection: "Autres",
      level: "Débutant",
      instructor: "Ing. Omar Diop",
      durationMinutes: 46,
      coverKey: "tech",
      sizeMb: 13.1,
      rating: 4.7,
      format: "video",
      mediaUrl: "https://fr.wikipedia.org/wiki/Suite_des_protocoles_Internet",
      defaultDownloaded: false,
      defaultBookmarked: false
    },
    {
      id: "math_analyse",
      title: "Analyse : Limites, Dérivées & Intégrales",
      subtitle: "Niveau Débutant · Variations, optimisation et aires",
      description: "Construisez des bases solides en calcul différentiel et intégral grâce à des interprétations géométriques claires, des méthodes pas à pas et des exercices guidés.",
      category: "Mathématiques",
      subSection: "Niveau Débutant",
      level: "Débutant",
      instructor: "Pr. Claire Moreau",
      durationMinutes: 45,
      coverKey: "design",
      sizeMb: 12.8,
      rating: 4.9,
      format: "video",
      mediaUrl: "https://fr.wikipedia.org/wiki/Analyse_(math%C3%A9matiques)",
      defaultDownloaded: true,
      defaultBookmarked: false
    },
    {
      id: "math_algebre",
      title: "Algèbre Linéaire & Probabilités",
      subtitle: "Niveau Intermédiaire · Matrices et variables aléatoires",
      description: "Explorez les fondements mathématiques de l’informatique et de la physique : systèmes linéaires, déterminants, lois de probabilité et espérance mathématique.",
      category: "Mathématiques",
      subSection: "Niveau Intermédiaire",
      level: "Intermédiaire",
      instructor: "Dr. Karim Toumi",
      durationMinutes: 50,
      coverKey: "humanities",
      sizeMb: 9.4,
      rating: 4.7,
      format: "audio_group",
      mediaUrl: "https://fr.wikipedia.org/wiki/Alg%C3%A8bre_lin%C3%A9aire",
      defaultDownloaded: false,
      defaultBookmarked: true
    },
    {
      id: "math_diff",
      title: "Équations Différentielles & Séries",
      subtitle: "Niveau Avancé · Modélisation continue et convergence",
      description: "Résolvez les équations différentielles linéaires du premier et second ordre, étudiez les séries numériques et appliquez-les aux phénomènes physiques et informatiques.",
      category: "Mathématiques",
      subSection: "Niveau Avancé",
      level: "Avancé",
      instructor: "Pr. Nadia Mansouri",
      durationMinutes: 58,
      coverKey: "design",
      sizeMb: 13.7,
      rating: 4.9,
      format: "video",
      mediaUrl: "https://fr.wikipedia.org/wiki/%C3%89quation_diff%C3%A9rentielle",
      defaultDownloaded: false,
      defaultBookmarked: false
    },
    {
      id: "phys_meca",
      title: "Mécanique Classique & Lois de Newton",
      subtitle: "Niveau Débutant · Cinématique, forces et énergie",
      description: "Analysez le mouvement des solides, tracez un bilan des forces rigoureux et utilisez les théorèmes énergétiques pour résoudre tout problème de mécanique.",
      category: "Physique",
      subSection: "Niveau Débutant",
      level: "Débutant",
      instructor: "Pr. Hélène Diallo",
      durationMinutes: 44,
      coverKey: "science",
      sizeMb: 15.3,
      rating: 4.8,
      format: "video",
      mediaUrl: "https://fr.wikipedia.org/wiki/M%C3%A9canique_newtonienne",
      defaultDownloaded: false,
      defaultBookmarked: false
    },
    {
      id: "phys_thermo",
      title: "Thermodynamique & Énergie",
      subtitle: "Niveau Intermédiaire · Gaz parfaits, chaleur et entropie",
      description: "Maîtrisez les premier et second principes de la thermodynamique, calculez travail et chaleur échangés et analysez le rendement des machines thermiques.",
      category: "Physique",
      subSection: "Niveau Intermédiaire",
      level: "Intermédiaire",
      instructor: "Dr. Marc Lefèvre",
      durationMinutes: 49,
      coverKey: "science",
      sizeMb: 10.9,
      rating: 4.8,
      format: "audio_group",
      mediaUrl: "https://fr.wikipedia.org/wiki/Thermodynamique",
      defaultDownloaded: false,
      defaultBookmarked: false
    },
    {
      id: "phys_em",
      title: "Électromagnétisme & Optique Ondulatoire",
      subtitle: "Niveau Avancé · Champs, induction et interférences",
      description: "Découvrez comment les équations de Maxwell unifient électricité, magnétisme et lumière, et comprenez diffraction, polarisation et régimes sinusoïdaux.",
      category: "Physique",
      subSection: "Niveau Avancé",
      level: "Avancé",
      instructor: "Dr. Laurent Fabre",
      durationMinutes: 56,
      coverKey: "science",
      sizeMb: 10.6,
      rating: 4.9,
      format: "audio_group",
      mediaUrl: "https://fr.wikipedia.org/wiki/%C3%89lectromagn%C3%A9tisme",
      defaultDownloaded: false,
      defaultBookmarked: false
    }
  ],
  lessons: [
    // Pentesting
    { id: "info_pentest_1", courseId: "info_pentest", orderIndex: 1, title: "Cadre légal, périmètre & autorisation écrite", summary: "Les règles indispensables avant tout audit de sécurité", durationMinutes: 16, content: "Un test d’intrusion professionnel ne commence jamais sans une autorisation écrite signée (lettre de mission / Rules of Engagement). Celle-ci précise les systèmes inclus, les horaires, les tests autorisés et la gestion confidentielle des découvertes.", keyTakeaway: "Sans autorisation explicite, toute tentative d’intrusion est illégale : la déontologie prime sur la technique.", exampleTitle: "Checklist d’avant-audit", exampleBlock: "1. Périmètre IP/domaines signé · 2. Contact d’urgence · 3. Clause de confidentialité", kind: "text", defaultCompleted: true },
    { id: "info_pentest_2", courseId: "info_pentest", orderIndex: 2, title: "Méthodologie OWASP Top 10 (approche défensive)", summary: "Identifier et prévenir les failles web les plus courantes", durationMinutes: 20, content: "Le classement OWASP Top 10 recense les risques majeurs des applications web : contrôle d’accès défaillant, injections, mauvaise configuration de sécurité et erreurs d’authentification. Chaque catégorie associe un risque à des mesures de remédiation précises (requêtes paramétrées, principe du moindre privilège).", keyTakeaway: "Corriger à la racine par validation serveur et requêtes préparées neutralise la plupart des failles web.", exampleTitle: "Principe clé", exampleBlock: "Requêtes SQL paramétrées + vérification systématique des rôles côté serveur.", kind: "text", defaultCompleted: false },
    { id: "info_pentest_3", courseId: "info_pentest", orderIndex: 3, title: "Rédiger un rapport d’audit clair et actionnable", summary: "Hiérarchiser les risques (CVSS) et guider la correction", durationMinutes: 18, content: "La valeur d’un pentester réside dans la clarté de son rapport. Un bon rapport sépare le résumé exécutif (pour la direction), le niveau de gravité (ex. score CVSS), l’impact métier et la procédure exacte de remédiation destinée aux développeurs.", keyTakeaway: "Un problème bien documenté avec une solution claire est corrigé beaucoup plus rapidement.", exampleTitle: "Structure type", exampleBlock: "Résumé exécutif -> Périmètre -> Constats (Critique/Élevé/Moyen) -> Plan de correction", kind: "text", defaultCompleted: false },

    // Kotlin
    { id: "info_kotlin_1", courseId: "info_kotlin", orderIndex: 1, title: "Sécurité face au null & types immuables", summary: "Éviter les NullPointerException grâce au typage fort", durationMinutes: 15, content: "En Kotlin, la distinction entre un type non-nullable (String) et nullable (String?) est vérifiée dès la compilation. Privilégiez val pour l’immuabilité et utilisez l’opérateur d’appel sécurisé ?. combiné à l’opérateur Elvis ?: pour exprimer des valeurs par défaut claires.", keyTakeaway: "Moins de mutabilité et des nullables explicites éliminent la majorité des plantages en production.", exampleTitle: "Exemple Kotlin", exampleBlock: "val nom: String? = profil?.fullName\nval affichage = nom?.trim().orEmpty().ifEmpty { \"Participant\" }", kind: "code", defaultCompleted: true },
    { id: "info_kotlin_2", courseId: "info_kotlin", orderIndex: 2, title: "Coroutines & Flow réactifs", summary: "Gérer les tâches asynchrones sans bloquer l’interface", durationMinutes: 17, content: "Les coroutines permettent d’écrire du code asynchrone de manière séquentielle grâce aux fonctions suspend. Associées à StateFlow et collectAsStateWithLifecycle(), elles garantissent des mises à jour d’écran fluides et respectueuses du cycle de vie Android.", keyTakeaway: "Ne bloquez jamais le thread principal : déléguez le réseau et le disque aux dispatchers adaptés.", exampleTitle: "Patron recommandé", exampleBlock: "viewModelScope.launch {\n  _etat.value = UiState.Loading\n  val result = repository.charger()\n  _etat.value = UiState.Success(result)\n}", kind: "code", defaultCompleted: false },
    { id: "info_kotlin_3", courseId: "info_kotlin", orderIndex: 3, title: "Architecture MVVM & séparation des couches", summary: "Structurer données, logique métier et écrans Compose", durationMinutes: 16, content: "Une application maintenable sépare l’interface déclarative (Composables), l’état (ViewModel) et l’accès aux données (Repository). Les écrans observent un état immuable et remontent des événements utilisateur.", keyTakeaway: "Un flux de données unidirectionnel rend le code facile à lire, tester et faire évoluer.", exampleTitle: "Flux unidirectionnel", exampleBlock: "Événement UI -> ViewModel -> Repository -> Nouvel UiState -> Recomposition Compose", kind: "text", defaultCompleted: false },

    // Ethical hacking
    { id: "info_ethical_1", courseId: "info_ethical", orderIndex: 1, title: "Éthique, responsabilité & défense en profondeur", summary: "Comprendre l’écosystème Red Team, Blue Team et Purple Team", durationMinutes: 14, content: "En cybersécurité, l’équipe rouge (Red Team) simule des scénarios autorisés pour tester la résilience, l’équipe bleue (Blue Team) surveille et protège l’infrastructure, et la Purple Team favorise leur collaboration continue.", keyTakeaway: "La défense en profondeur empile plusieurs barrières indépendantes pour limiter l’impact d’un incident.", exampleTitle: "Couches de protection", exampleBlock: "Sensibilisation -> MFA -> Chiffrement -> Pare-feu -> Journalisation & Sauvegardes", kind: "text", defaultCompleted: false },
    { id: "info_ethical_2", courseId: "info_ethical", orderIndex: 2, title: "Hygiène numérique & authentification forte", summary: "Mots de passe, gestionnaires et double authentification (MFA)", durationMinutes: 14, content: "La compromission de comptes reste l’une des causes majeures d’incidents. L’usage de mots de passe uniques et longs stockés dans un gestionnaire fiable, couplé à l’authentification multifacteur (MFA / Passkeys), réduit fortement ce risque.", keyTakeaway: "Un mot de passe unique par service + MFA bloque la majorité des prises de contrôle de compte.", exampleTitle: "Bonnes pratiques", exampleBlock: "14+ caractères aléatoires · Pas de réutilisation · MFA sur messagerie et admin", kind: "text", defaultCompleted: false },
    { id: "info_ethical_3", courseId: "info_ethical", orderIndex: 3, title: "Surveillance, journaux & réponse aux incidents", summary: "Détecter tôt, isoler proprement et restaurer sereinement", durationMinutes: 14, content: "Une posture défensive efficace repose sur la journalisation sécurisée des événements, la détection d’anomalies, des sauvegardes régulières hors-ligne (règle 3-2-1) et un plan clair de réponse à incident.", keyTakeaway: "La règle 3-2-1 garantit de retrouver ses données même après sinistre ou rançongiciel.", exampleTitle: "Règle de sauvegarde 3-2-1", exampleBlock: "3 copies · 2 supports différents · 1 copie hors-site / hors-ligne", kind: "text", defaultCompleted: false },

    // AI & Algorithms
    { id: "info_algo_1", courseId: "info_algo", orderIndex: 1, title: "Complexité asymptotique (Big O)", summary: "Comparer temps d’exécution et mémoire des algorithmes", durationMinutes: 18, content: "La notation O(·) mesure comment le nombre d’opérations croît avec la taille n de l’entrée. Une recherche dichotomique en O(log n) sur un tableau trié surclasse largement un parcours linéaire en O(n) ou une double boucle en O(n²).", keyTakeaway: "Choisir la bonne structure de données réduit drastiquement le temps de calcul.", exampleTitle: "Échelle typique", exampleBlock: "O(1) hachage < O(log n) dichotomie < O(n log n) tri fusion < O(n²) insertion", kind: "formula", defaultCompleted: false },
    { id: "info_algo_2", courseId: "info_algo", orderIndex: 2, title: "Graphes, BFS et Dijkstra", summary: "Modéliser réseaux, cartes et dépendances", durationMinutes: 17, content: "Le parcours en largeur (BFS) utilise une file pour trouver le chemin avec le moins d’arêtes, tandis que Dijkstra calcule la distance minimale sur un graphe à poids positifs.", keyTakeaway: "File FIFO pour BFS, pile LIFO pour DFS, file de priorité pour Dijkstra.", exampleTitle: "Cas d’usage", exampleBlock: "GPS routier -> Dijkstra / A* · Dépendances -> Tri topologique", kind: "text", defaultCompleted: false },
    { id: "info_algo_3", courseId: "info_algo", orderIndex: 3, title: "Machine Learning supervisé", summary: "Entraînement, validation, test et surapprentissage", durationMinutes: 17, content: "Un modèle ajuste ses paramètres pour minimiser une perte sur des exemples étiquetés. Évaluez-le toujours sur un jeu de test indépendant pour détecter le surapprentissage.", keyTakeaway: "Un bon modèle généralise sur des données jamais vues.", exampleTitle: "Découpage recommandé", exampleBlock: "70% entraînement · 15% validation · 15% test final", kind: "text", defaultCompleted: false },

    // Linux & Networks
    { id: "info_linux_1", courseId: "info_linux", orderIndex: 1, title: "Modèle TCP/IP & adressage IP", summary: "Comprendre comment circulent les paquets sur un réseau", durationMinutes: 15, content: "Le modèle TCP/IP structure la communication en quatre couches : Accès réseau, Internet (IP), Transport (TCP/UDP) et Application (HTTP, DNS, SSH). TCP garantit la fiabilité par accusés de réception tandis qu’UDP privilégie la rapidité.", keyTakeaway: "TCP pour la fiabilité (web, fichiers), UDP pour la faible latence (audio/vidéo en direct).", exampleTitle: "Ports usuels", exampleBlock: "22 SSH · 53 DNS · 80 HTTP · 443 HTTPS", kind: "code", defaultCompleted: false },
    { id: "info_linux_2", courseId: "info_linux", orderIndex: 2, title: "Permissions Linux & principe du moindre privilège", summary: "Gérer utilisateurs, groupes et droits rwx", durationMinutes: 16, content: "Sous Linux, chaque fichier possède des permissions de lecture (r=4), écriture (w=2) et exécution (x=1) pour le propriétaire, le groupe et les autres. N’attribuez jamais chmod 777 sur un serveur de production.", keyTakeaway: "Accordez toujours le strict minimum de droits nécessaire à chaque service.", exampleTitle: "Notation octale", exampleBlock: "chmod 640 config.env  # rw- propriétaire, r-- groupe, --- autres", kind: "code", defaultCompleted: false },
    { id: "info_linux_3", courseId: "info_linux", orderIndex: 3, title: "Pare-feu & durcissement de base", summary: "Fermer les ports inutiles et sécuriser SSH", durationMinutes: 15, content: "Un pare-feu configuré en politique « refuser par défaut » n’autorise que les services indispensables (ex. HTTPS 443, SSH par clé publique). La désactivation de la connexion root directe limite la surface d’exposition.", keyTakeaway: "Moins de services exposés = moins de risques potentiels.", exampleTitle: "Commandes de base", exampleBlock: "ufw default deny incoming\nufw allow 443/tcp\nufw enable", kind: "code", defaultCompleted: false },

    // Math Analyse
    { id: "math_analyse_1", courseId: "math_analyse", orderIndex: 1, title: "Limites et continuité des fonctions", summary: "Comprendre le comportement local et à l’infini", durationMinutes: 14, content: "La limite de f(x) quand x tend vers a décrit la valeur vers laquelle s’approche f(x). Une fonction est continue en a lorsque sa limite en a existe, est finie et est égale à f(a).", keyTakeaway: "Le théorème des valeurs intermédiaires repose sur la continuité.", exampleTitle: "Forme indéterminée levée", exampleBlock: "(x² - 4) / (x - 2) = x + 2 → limite 4 quand x → 2", kind: "formula", defaultCompleted: true },
    { id: "math_analyse_2", courseId: "math_analyse", orderIndex: 2, title: "Dérivation & étude des variations", summary: "Taux de variation, tangente et extremums", durationMinutes: 16, content: "Le nombre dérivé f'(a) est la pente de la tangente en a. Le signe de f'(x) indique directement si f est croissante ou décroissante.", keyTakeaway: "Là où f' s’annule en changeant de signe, f admet un extremum local.", exampleTitle: "Dérivées usuelles", exampleBlock: "(xⁿ)' = n·xⁿ⁻¹ · (eˣ)' = eˣ · (ln x)' = 1/x", kind: "formula", defaultCompleted: false },
    { id: "math_analyse_3", courseId: "math_analyse", orderIndex: 3, title: "Primitives & calcul intégral", summary: "Aire sous la courbe et théorème fondamental", durationMinutes: 15, content: "Si F' = f, alors l’intégrale de f entre a et b vaut F(b) − F(a).", keyTakeaway: "Vérifiez toujours une primitive en la dérivant.", exampleTitle: "Application directe", exampleBlock: "∫₀² 3x² dx = [x³]₀² = 8", kind: "formula", defaultCompleted: false },

    // Math Algèbre
    { id: "math_algebre_1", courseId: "math_algebre", orderIndex: 1, title: "Espaces vectoriels & bases", summary: "Indépendance linéaire et dimension", durationMinutes: 16, content: "Une famille libre et génératrice d’un espace vectoriel E forme une base dont le cardinal est la dimension de E.", keyTakeaway: "Tout vecteur se décompose de façon unique dans une base.", exampleTitle: "Base canonique", exampleBlock: "u = (1, 0), v = (0, 1) ⇒ (3, -2) = 3u - 2v", kind: "formula", defaultCompleted: false },
    { id: "math_algebre_2", courseId: "math_algebre", orderIndex: 2, title: "Matrices, déterminants & systèmes", summary: "Résoudre AX = B et inversibilité", durationMinutes: 17, content: "Une matrice carrée A est inversible si et seulement si det(A) ≠ 0.", keyTakeaway: "Le pivot de Gauss triangule efficacement tout système linéaire.", exampleTitle: "Déterminant 2×2", exampleBlock: "det([[a, b], [c, d]]) = a·d − b·c", kind: "formula", defaultCompleted: false },
    { id: "math_algebre_3", courseId: "math_algebre", orderIndex: 3, title: "Probabilités & loi binomiale", summary: "Bayes, indépendance et espérance", durationMinutes: 17, content: "P(A|B) = P(A∩B)/P(B). Pour X ~ B(n, p), E(X) = n·p et V(X) = n·p·(1 − p).", keyTakeaway: "Indépendance ⇔ P(A∩B) = P(A)·P(B).", exampleTitle: "Loi binomiale", exampleBlock: "X ~ B(10, 0.5) ⇒ E(X) = 5", kind: "formula", defaultCompleted: false },

    // Math Diff
    { id: "math_diff_1", courseId: "math_diff", orderIndex: 1, title: "Équations différentielles du 1er ordre", summary: "Solutions homogènes et méthode de variation de la constante", durationMinutes: 20, content: "L’équation linéaire y' + a·y = b admet une solution générale formée de la solution homogène C·e^(−at) additionnée d’une solution particulière.", keyTakeaway: "La condition initiale y(t₀) = y₀ fixe la constante C de façon unique.", exampleTitle: "Circuit RC", exampleBlock: "u'(t) + u(t)/τ = E/τ ⇒ u(t) = E·(1 − e^(−t/τ))", kind: "formula", defaultCompleted: false },
    { id: "math_diff_2", courseId: "math_diff", orderIndex: 2, title: "Équations du 2e ordre à coefficients constants", summary: "Équation caractéristique et régimes oscillatoires", durationMinutes: 19, content: "Selon le discriminant Δ de l’équation caractéristique r² + b·r + c = 0, le système suit un régime apériodique (Δ > 0), critique (Δ = 0) ou pseudo-périodique amorti (Δ < 0).", keyTakeaway: "Le signe de Δ gouverne la nature physique du mouvement ou du signal.", exampleTitle: "Oscillateur harmonique", exampleBlock: "x'' + ω₀²·x = 0 ⇒ x(t) = A·cos(ω₀t + φ)", kind: "formula", defaultCompleted: false },
    { id: "math_diff_3", courseId: "math_diff", orderIndex: 3, title: "Séries numériques & critères de convergence", summary: "Séries géométriques, de Riemann et règle de d’Alembert", durationMinutes: 19, content: "Une série géométrique Σqⁿ converge si et seulement si |q| < 1 vers 1/(1−q). Une série de Riemann Σ1/nᵅ converge si et seulement si α > 1.", keyTakeaway: "Une condition nécessaire (mais non suffisante) est que le terme général tende vers 0.", exampleTitle: "Série géométrique", exampleBlock: "Σₙ₌₀^∞ (1/2)ⁿ = 1 / (1 − 1/2) = 2", kind: "formula", defaultCompleted: false },

    // Physique Mécanique
    { id: "phys_meca_1", courseId: "phys_meca", orderIndex: 1, title: "Cinématique : position, vitesse et accélération", summary: "Décrire un mouvement par dérivations successives", durationMinutes: 14, content: "v = dr/dt et a = dv/dt. Dans un mouvement rectiligne uniformément accéléré, la vitesse varie linéairement avec le temps.", keyTakeaway: "Toujours préciser référentiel et repère avant de projeter.", exampleTitle: "MRUA", exampleBlock: "v(t) = a·t + v₀ · x(t) = ½·a·t² + v₀·t + x₀", kind: "formula", defaultCompleted: false },
    { id: "phys_meca_2", courseId: "phys_meca", orderIndex: 2, title: "Les trois lois de Newton", summary: "Inertie, relation fondamentale et action-réaction", durationMinutes: 15, content: "Dans un référentiel galiléen, ΣF_ext = m·a.", keyTakeaway: "Un bilan des forces complet est indispensable.", exampleTitle: "Deuxième loi", exampleBlock: "ΣF = m · a  (F en N, m en kg, a en m·s⁻²)", kind: "formula", defaultCompleted: false },
    { id: "phys_meca_3", courseId: "phys_meca", orderIndex: 3, title: "Travail & conservation de l’énergie", summary: "Bilans énergétiques rapides", durationMinutes: 15, content: "Sans frottements, l’énergie mécanique Em = Ec + Ep demeure constante.", keyTakeaway: "Ec = ½·m·v² et Ep = m·g·z.", exampleTitle: "Chute libre", exampleBlock: "m·g·h = ½·m·v² ⇒ v = √(2·g·h)", kind: "formula", defaultCompleted: false },

    // Physique Thermo
    { id: "phys_thermo_1", courseId: "phys_thermo", orderIndex: 1, title: "Loi des gaz parfaits & transformations", summary: "Relier pression, volume et température", durationMinutes: 16, content: "Un gaz parfait vérifie P·V = n·R·T avec T en kelvin (K = °C + 273,15). On distingue les transformations isotherme (T cst), isobare (P cst), isochore (V cst) et adiabatique (Q = 0).", keyTakeaway: "Toujours convertir la température en kelvin dans la loi des gaz parfaits.", exampleTitle: "Équation d’état", exampleBlock: "P·V = n·R·T  (R ≈ 8,314 J·mol⁻¹·K⁻¹)", kind: "formula", defaultCompleted: false },
    { id: "phys_thermo_2", courseId: "phys_thermo", orderIndex: 2, title: "Premier principe : conservation de l’énergie", summary: "Variation d’énergie interne, travail W et chaleur Q", durationMinutes: 17, content: "Pour un système fermé au repos macroscopique, ΔU = W + Q. Pour un gaz parfait, l’énergie interne ne dépend que de la température (première loi de Joule).", keyTakeaway: "En convention thermodynamique, W et Q reçus par le système sont comptés positivement.", exampleTitle: "Transformation isotherme (gaz parfait)", exampleBlock: "ΔT = 0 ⇒ ΔU = 0 ⇒ Q = −W", kind: "formula", defaultCompleted: false },
    { id: "phys_thermo_3", courseId: "phys_thermo", orderIndex: 3, title: "Second principe, entropie & rendement", summary: "Sens d’évolution spontané et cycle de Carnot", durationMinutes: 16, content: "L’entropie S mesure le degré d’irréversibilité. Le rendement maximal d’un moteur thermique opérant entre une source chaude Tc et froide Tf est borné par le rendement de Carnot η = 1 − Tf/Tc.", keyTakeaway: "Aucun moteur thermique réel ne peut dépasser le rendement de Carnot.", exampleTitle: "Rendement de Carnot", exampleBlock: "η_max = 1 − T_f / T_c  (températures en kelvin)", kind: "formula", defaultCompleted: false },

    // Physique EM
    { id: "phys_em_1", courseId: "phys_em", orderIndex: 1, title: "Champ électrostatique & force de Lorentz", summary: "Interaction électrique et magnétique", durationMinutes: 18, content: "Une charge q placée dans un champ électrique E et un champ magnétique B subit F = q·(E + v ∧ B).", keyTakeaway: "Le champ électrique décroît en 1/r² autour d’une charge ponctuelle.", exampleTitle: "Force de Lorentz", exampleBlock: "F = q·(E + v ∧ B)", kind: "formula", defaultCompleted: false },
    { id: "phys_em_2", courseId: "phys_em", orderIndex: 2, title: "Induction & loi de Faraday", summary: "Flux magnétique variable et tension induite", durationMinutes: 19, content: "e = −dΦ/dt : les effets induits s’opposent à la cause qui leur donne naissance (loi de Lenz).", keyTakeaway: "Alternateurs et transformateurs exploitent directement l’induction.", exampleTitle: "Faraday-Lenz", exampleBlock: "e = − dΦ / dt", kind: "formula", defaultCompleted: false },
    { id: "phys_em_3", courseId: "phys_em", orderIndex: 3, title: "Ondes lumineuses & interférences", summary: "Relation λ = c/f et franges d’Young", durationMinutes: 19, content: "Deux ondes cohérentes interfèrent constructivement quand δ = k·λ et destructivement quand δ = (k + ½)·λ.", keyTakeaway: "Interfrange d’Young : i = (λ·D)/a.", exampleTitle: "Célérité", exampleBlock: "c ≈ 3 × 10⁸ m/s · λ = c / f", kind: "formula", defaultCompleted: false }
  ],
  questions: [
    // Pentesting
    { id: "q_pt_1", courseId: "info_pentest", question: "Quel document est obligatoire avant de commencer tout test d’intrusion ?", options: ["Une simple conversation orale", "Une autorisation écrite définissant le périmètre", "Une publication sur un forum", "Aucun document si le site est public"], correctIndex: 1, explanation: "Sans accord écrit précis, un test d’intrusion est illégal." },
    { id: "q_pt_2", courseId: "info_pentest", question: "Quelle pratique prévient le plus efficacement les injections SQL côté serveur ?", options: ["Masquer le code HTML", "Utiliser des requêtes paramétrées", "Allonger le mot de passe", "Désactiver le HTTPS"], correctIndex: 1, explanation: "Les requêtes préparées séparent strictement le code SQL des données utilisateur." },
    { id: "q_pt_3", courseId: "info_pentest", question: "Que sert à évaluer le score CVSS dans un rapport d’audit ?", options: ["La vitesse d’Internet", "La gravité technique d’une vulnérabilité", "Le nombre de développeurs", "Le coût du serveur"], correctIndex: 1, explanation: "CVSS fournit une échelle normalisée de sévérité (de Faible à Critique)." },
    { id: "q_pt_4", courseId: "info_pentest", question: "Que contient impérativement un rapport de pentest de qualité ?", options: ["Uniquement des captures d’écran", "Gravité, impact métier et plan de remédiation", "Des mots de passe en clair diffusés publiquement", "Uniquement le nom du client"], correctIndex: 1, explanation: "Les équipes techniques et métiers ont besoin de comprendre le risque et comment le corriger." },
    { id: "q_pt_5", courseId: "info_pentest", question: "Quel organisme publie le référentiel Top 10 des risques applicatifs web ?", options: ["NASA", "OWASP", "IEEE Audio", "FIFA"], correctIndex: 1, explanation: "L’OWASP maintient des standards ouverts pour sécuriser les applications web." },
    // Kotlin
    { id: "q_kt_1", courseId: "info_kotlin", question: "Quel opérateur Kotlin fournit une valeur par défaut si une expression est null ?", options: ["!!", "Elvis ?:", "::", "as?"], correctIndex: 1, explanation: "?: retourne l’opérande de droite quand celui de gauche vaut null." },
    { id: "q_kt_2", courseId: "info_kotlin", question: "Quel mot-clé déclare une référence immuable en Kotlin ?", options: ["var", "const", "val", "let"], correctIndex: 2, explanation: "val empêche toute réassignation de la référence." },
    { id: "q_kt_3", courseId: "info_kotlin", question: "À quoi sert collectAsStateWithLifecycle() en Jetpack Compose ?", options: ["Compiler plus vite", "Observer un Flow selon le cycle de vie Android", "Créer une base SQL", "Supprimer le ViewModel"], correctIndex: 1, explanation: "Il interrompt automatiquement la collecte quand l’écran passe en arrière-plan." },
    { id: "q_kt_4", courseId: "info_kotlin", question: "Dans MVVM, quel composant expose l’état à l’écran Compose ?", options: ["Le ViewModel", "strings.xml", "Le DAO brut", "Le manifeste"], correctIndex: 0, explanation: "Le ViewModel centralise l’état sous forme de StateFlow." },
    { id: "q_kt_5", courseId: "info_kotlin", question: "Pourquoi utiliser les fonctions suspend avec les coroutines ?", options: ["Bloquer le thread UI", "Écrire du code asynchrone sans bloquer le thread", "Désactiver le GC", "Remplacer les objets"], correctIndex: 1, explanation: "Une fonction suspend peut reprendre plus tard sans monopoliser le thread." },
    // Ethical hacking
    { id: "q_eh_1", courseId: "info_ethical", question: "Quelle équipe est chargée de surveiller et défendre le système d’information ?", options: ["Blue Team", "Green Team", "Yellow Team", "White Noise"], correctIndex: 0, explanation: "La Blue Team assure détection, durcissement et réponse aux incidents." },
    { id: "q_eh_2", courseId: "info_ethical", question: "Que signifie la règle de sauvegarde 3-2-1 ?", options: ["3 mots de passe, 2 emails, 1 clé", "3 copies, 2 supports différents, 1 copie hors-site", "3 serveurs éteints", "1 sauvegarde tous les 32 jours"], correctIndex: 1, explanation: "Elle protège contre pannes matérielles, erreurs humaines et rançongiciels." },
    { id: "q_eh_3", courseId: "info_ethical", question: "Quelle mesure renforce le plus un compte protégé par mot de passe ?", options: ["Écrire le mot de passe en majuscules", "Activer l’authentification multifacteur (MFA)", "Changer de fond d’écran", "Partager le compte en équipe"], correctIndex: 1, explanation: "Le MFA ajoute un second facteur indépendant du mot de passe." },
    { id: "q_eh_4", courseId: "info_ethical", question: "Qu’est-ce que la défense en profondeur ?", options: ["Un seul antivirus puissant", "La superposition de plusieurs barrières de sécurité", "Couper définitivement Internet", "Cacher l’écran"], correctIndex: 1, explanation: "Si une couche cède, les couches suivantes limitent l’impact." },
    { id: "q_eh_5", courseId: "info_ethical", question: "Quel principe limite les droits d’un utilisateur au strict nécessaire ?", options: ["Moindre privilège", "Accès administrateur universel", "Mot de passe partagé", "Ouverture totale"], correctIndex: 0, explanation: "Le moindre privilège réduit les conséquences d’une erreur ou compromission." },
    // AI & Algo
    { id: "q_algo_1", courseId: "info_algo", question: "Quelle est la complexité d’une recherche dichotomique sur un tableau trié ?", options: ["O(n²)", "O(n)", "O(log n)", "O(1)"], correctIndex: 2, explanation: "L’intervalle de recherche est divisé par deux à chaque étape." },
    { id: "q_algo_2", courseId: "info_algo", question: "Quelle structure sert à un parcours en largeur (BFS) ?", options: ["Une file (FIFO)", "Une pile (LIFO)", "Un ensemble vide", "Un graphe complet"], correctIndex: 0, explanation: "On traite les sommets niveau par niveau." },
    { id: "q_algo_3", courseId: "info_algo", question: "Quel algorithme trouve le plus court chemin à poids positifs ?", options: ["Tri à bulles", "Dijkstra", "DFS", "Euclide"], correctIndex: 1, explanation: "Dijkstra extrait toujours le sommet le plus proche non exploré." },
    { id: "q_algo_4", courseId: "info_algo", question: "Qu’est-ce que le surapprentissage (overfitting) ?", options: ["Un modèle performant en entraînement mais faible en test", "Un disque plein", "Une erreur de syntaxe", "Un CPU trop chaud"], correctIndex: 0, explanation: "Le modèle mémorise le bruit au lieu de généraliser." },
    { id: "q_algo_5", courseId: "info_algo", question: "Complexité moyenne d’accès par clé dans une table de hachage ?", options: ["O(n)", "O(n log n)", "O(log n)", "O(1)"], correctIndex: 3, explanation: "Le hachage donne un accès quasi direct." },
    // Linux
    { id: "q_lin_1", courseId: "info_linux", question: "Quel port par défaut utilise HTTPS ?", options: ["22", "53", "80", "443"], correctIndex: 3, explanation: "HTTPS sécurisé par TLS écoute sur le port 443." },
    { id: "q_lin_2", courseId: "info_linux", question: "Que signifie chmod 640 sur un fichier Linux ?", options: ["Tous les droits pour tous", "rw- propriétaire, r-- groupe, aucun droit autres", "Lecture seule pour tous", "Exécution uniquement"], correctIndex: 1, explanation: "6 = 4+2 (rw-), 4 = r--, 0 = ---." },
    { id: "q_lin_3", courseId: "info_linux", question: "Quel protocole privilégie la faible latence pour l’audio/vidéo en direct ?", options: ["UDP", "FTP", "SMTP", "POP3"], correctIndex: 0, explanation: "UDP évite les retransmissions bloquantes." },
    { id: "q_lin_4", courseId: "info_linux", question: "Quel port utilise le service SSH par défaut ?", options: ["22", "25", "110", "8080"], correctIndex: 0, explanation: "SSH fonctionne classiquement sur le port 22." },
    { id: "q_lin_5", courseId: "info_linux", question: "Quelle politique initiale est recommandée sur un pare-feu serveur ?", options: ["Tout autoriser", "Refuser le trafic entrant par défaut", "Ouvrir le port 23", "Désactiver les logs"], correctIndex: 1, explanation: "On n’ouvre ensuite explicitement que les ports nécessaires." },
    // Math Analyse
    { id: "q_an_1", courseId: "math_analyse", question: "Quelle est la dérivée de f(x) = x³ ?", options: ["x²", "3x²", "3x", "x⁴/4"], correctIndex: 1, explanation: "(xⁿ)' = n·xⁿ⁻¹ donne 3x²." },
    { id: "q_an_2", courseId: "math_analyse", question: "Que représente géométriquement f'(a) ?", options: ["L’aire sous la courbe", "La pente de la tangente en a", "La limite en +∞", "L’ordonnée à l’origine"], correctIndex: 1, explanation: "f'(a) est le coefficient directeur de la tangente." },
    { id: "q_an_3", courseId: "math_analyse", question: "Que vaut ∫₀² 3x² dx ?", options: ["6", "4", "8", "12"], correctIndex: 2, explanation: "[x³]₀² = 2³ − 0 = 8." },
    { id: "q_an_4", courseId: "math_analyse", question: "Si f'(x) < 0 sur I, alors f est :", options: ["Croissante", "Constante", "Strictement décroissante", "Négative"], correctIndex: 2, explanation: "La dérivée négative traduit une décroissance." },
    { id: "q_an_5", courseId: "math_analyse", question: "Quelle est la dérivée de ln(x) pour x > 0 ?", options: ["eˣ", "1/x", "x", "−1/x²"], correctIndex: 1, explanation: "(ln x)' = 1/x." },
    // Math Algèbre
    { id: "q_alg_1", courseId: "math_algebre", question: "À quelle condition une matrice carrée A est-elle inversible ?", options: ["Trace nulle", "det(A) ≠ 0", "Termes positifs", "Symétrique"], correctIndex: 1, explanation: "det(A) non nul garantit l’existence de A⁻¹." },
    { id: "q_alg_2", courseId: "math_algebre", question: "Quelle est la dimension de ℝ³ ?", options: ["1", "2", "3", "6"], correctIndex: 2, explanation: "La base canonique compte 3 vecteurs." },
    { id: "q_alg_3", courseId: "math_algebre", question: "Quel est le déterminant de [[3, 1], [2, 4]] ?", options: ["10", "14", "12", "5"], correctIndex: 0, explanation: "3×4 − 1×2 = 10." },
    { id: "q_alg_4", courseId: "math_algebre", question: "Pour X ~ B(n, p), que vaut E(X) ?", options: ["n + p", "n·p", "p(1−p)", "n/p"], correctIndex: 1, explanation: "L’espérance d’une binomiale est n·p." },
    { id: "q_alg_5", courseId: "math_algebre", question: "Deux événements A et B sont indépendants si :", options: ["P(A∩B) = 0", "P(A∪B) = 1", "P(A∩B) = P(A)·P(B)", "P(A) = P(B)"], correctIndex: 2, explanation: "La probabilité de l’intersection égale le produit." },
    // Math Diff
    { id: "q_df_1", courseId: "math_diff", question: "Quelle est la solution générale de y' + 2y = 0 ?", options: ["C·e^(2t)", "C·e^(−2t)", "C·t²", "C·sin(2t)"], correctIndex: 1, explanation: "Pour y' + a·y = 0, y(t) = C·e^(−at)." },
    { id: "q_df_2", courseId: "math_diff", question: "Pour quelle valeur de q la série géométrique Σqⁿ converge-t-elle ?", options: ["q > 1", "|q| < 1", "q = 1", "q ≤ −1"], correctIndex: 1, explanation: "La somme vaut alors 1/(1 − q)." },
    { id: "q_df_3", courseId: "math_diff", question: "Quel régime correspond à Δ < 0 pour r² + br + c = 0 ?", options: ["Apériodique", "Critique", "Pseudo-périodique (oscillant)", "Divergent constant"], correctIndex: 2, explanation: "Des racines complexes conjuguées produisent des oscillations amorties." },
    { id: "q_df_4", courseId: "math_diff", question: "La série de Riemann Σ1/nᵅ converge si et seulement si :", options: ["α > 0", "α ≥ 1", "α > 1", "α < 0"], correctIndex: 2, explanation: "La série harmonique (α = 1) diverge." },
    { id: "q_df_5", courseId: "math_diff", question: "Que fixe la condition initiale y(0) = y₀ ?", options: ["La constante d’intégration C", "L’ordre de l’équation", "La variable t", "La convergence"], correctIndex: 0, explanation: "Elle sélectionne l’unique courbe intégrale passant par (0, y₀)." },
    // Physique Meca
    { id: "q_meca_1", courseId: "phys_meca", question: "Que vaut la dérivée temporelle du vecteur vitesse ?", options: ["La position", "La masse", "L’accélération", "Le travail"], correctIndex: 2, explanation: "a(t) = dv(t)/dt." },
    { id: "q_meca_2", courseId: "phys_meca", question: "Formule de la deuxième loi de Newton ?", options: ["E = mc²", "ΣF = m·a", "P = UI", "v = d/t"], correctIndex: 1, explanation: "En référentiel galiléen, ΣF_ext = m·a." },
    { id: "q_meca_3", courseId: "phys_meca", question: "Expression de l’énergie cinétique ?", options: ["m·g·z", "m·v", "½·m·v²", "F·d"], correctIndex: 2, explanation: "Ec = ½·m·v²." },
    { id: "q_meca_4", courseId: "phys_meca", question: "Quelle grandeur se conserve sans frottement ?", options: ["Vitesse seule", "Énergie mécanique Em = Ec + Ep", "Énergie cinétique seule", "Poids"], correctIndex: 1, explanation: "Sans force non conservative, Em reste constante." },
    { id: "q_meca_5", courseId: "phys_meca", question: "Unité de la force dans le SI ?", options: ["Joule", "Watt", "Newton", "Pascal"], correctIndex: 2, explanation: "1 N = 1 kg·m·s⁻²." },
    // Physique Thermo
    { id: "q_th_1", courseId: "phys_thermo", question: "Quelle unité de température doit-on utiliser dans PV = nRT ?", options: ["Celsius", "Kelvin", "Fahrenheit", "Joule"], correctIndex: 1, explanation: "T(K) = T(°C) + 273,15." },
    { id: "q_th_2", courseId: "phys_thermo", question: "Une transformation sans échange de chaleur (Q = 0) est dite :", options: ["Isotherme", "Isobare", "Adiabatique", "Isochore"], correctIndex: 2, explanation: "Adiabatique signifie thermiquement isolée." },
    { id: "q_th_3", courseId: "phys_thermo", question: "Énoncé du premier principe pour un système fermé au repos ?", options: ["ΔU = W + Q", "P = UI", "PV = constante", "ΔS = 0"], correctIndex: 0, explanation: "La variation d’énergie interne égale la somme travail + chaleur." },
    { id: "q_th_4", courseId: "phys_thermo", question: "Quel rendement théorique borne tout moteur entre Tf et Tc ?", options: ["η = 1 − Tf/Tc", "η = Tc/Tf", "η = 1 + Tf/Tc", "η = Tf/Tc"], correctIndex: 0, explanation: "C’est le rendement maximal de Carnot." },
    { id: "q_th_5", courseId: "phys_thermo", question: "Que signifie une transformation isochore ?", options: ["Volume constant", "Pression constante", "Température constante", "Entropie constante"], correctIndex: 0, explanation: "Dans une enceinte rigide, V reste constant donc W = 0." },
    // Physique EM
    { id: "q_em_1", courseId: "phys_em", question: "Relation entre λ, c et f dans le vide ?", options: ["λ = c·f", "λ = c/f", "λ = f/c", "λ = c²·f"], correctIndex: 1, explanation: "Une onde parcourt λ en une période 1/f." },
    { id: "q_em_2", courseId: "phys_em", question: "Que décrit la loi de Faraday e = −dΦ/dt ?", options: ["Dilatation", "Induction électromagnétique", "Réfraction", "Gravité"], correctIndex: 1, explanation: "Un flux variable engendre une tension induite." },
    { id: "q_em_3", courseId: "phys_em", question: "Condition d’interférence constructive ?", options: ["δ = k·λ", "δ = (k+½)·λ", "Amplitude nulle", "Milieu solide"], correctIndex: 0, explanation: "Les ondes arrivent alors en phase." },
    { id: "q_em_4", courseId: "phys_em", question: "Expression de la force de Lorentz ?", options: ["q·(E + v ∧ B)", "m·g", "q/r²", "B·I"], correctIndex: 0, explanation: "Combinaison des composantes électrique et magnétique." },
    { id: "q_em_5", courseId: "phys_em", question: "Célérité de la lumière dans le vide ?", options: ["340 m/s", "3×10⁶ m/s", "3×10⁸ m/s", "3×10¹⁰ m/s"], correctIndex: 2, explanation: "c ≈ 3×10⁸ m/s." }
  ]
};
