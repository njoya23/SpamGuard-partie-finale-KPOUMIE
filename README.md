# SpamGuard

Projet Android (TP Développement des Services et Applications Mobiles - Partie Finale).

## Étudiant
- **Nom :** KPOUMIE NJOYA
- **Classe :** IR

## Branche
- `feature/api-hebergee` (API hébergée : https://spamguard.sikapal.org)

## Contenu livré
- Intégration de l'API hébergée via Retrofit (`RetrofitClient`).
- Ajout de l'appel `GET /api/sante` (modèle `EtatServeur`, `ApiService`, `AnalyseRepository`, `AnalyseViewModel`, `MainActivity`) en respectant MVVM.
- Pastille d'état serveur (Vérification… / Serveur en ligne / Serveur hors ligne) vérifiée au `onResume()` et au clic.
- Gestion d'erreurs réseau détaillée (`onFailure` affiche la classe + message de l'exception et journalise dans Logcat).
- Document de réponses : voir `REPONSES.md`.
- Captures téléphone : `captures/capture_serveur_en_ligne.jpg` et `captures/capture_serveur_hors_ligne.jpg`.

## Questions de compréhension (résumé)
Les réponses détaillées sont dans `REPONSES.md`.
1. Une seule ligne change (la `BASE_URL`) car l'URL est centralisée dans `RetrofitClient` et le reste (modèles, ViewModel, UI) dépend du contrat JSON, identique entre API locale et hébergée.
2. `10.0.2.2` est l'alias de la machine hôte *vu depuis l'émulateur* ; sur un vrai téléphone ce n'est pas le PC.
3. `onFailure` = échec de transport (pas de réponse HTTP) ; `onResponse` avec 404/422 = réponse HTTP d'erreur renvoyée par le serveur.
4. `network_security_config.xml` n'est plus nécessaire car l'API est en HTTPS (le cleartext HTTP local n'est plus utilisé).
