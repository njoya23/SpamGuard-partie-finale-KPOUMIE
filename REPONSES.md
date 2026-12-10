# REPONSES — TP SpamGuard (Partie Finale)

**Nom :** KPOUMIE NJOYA  
**Classe :** IR

> Dépôt : `feature/api-hebergee` — API cible : `https://spamguard.sikapal.org`

---

## Partie A — Explorer l'API avant de coder

### 1. Test `GET /api/sante` (téléphone / PC)

Réponse observée :
```json
{"statut":"ok"}
```

### 2. Documentation interactive

Swagger UI disponible sur : `https://spamguard.sikapal.org/docs` (générée automatiquement par FastAPI).

### 3. Tableau des routes

| Méthode | URL | Corps envoyé (JSON) | Code HTTP reçu | Réponse (JSON) |
|---|---|---|---|---|
| GET | `/api/sante` | *(aucun)* | 200 | `{"statut":"ok"}` |
| GET | `/api/modele` | *(aucun)* | 200 | `{"algorithme":"Naive Bayes","exactitude":0.9874,"precision_spam":0.9927,"rappel_spam":0.9128,"f1_spam":0.951,"nb_entrainement":4459,"nb_test":1115,"date_entrainement":"2026-11-11 19:17"}` |
| POST | `/api/analyser` | `{"texte":"Felicitation vous avez gagne un iPhone gratuit cliquez ici"}` | 200 | `{"spam":true,"label":"spam","probabilite_spam":0.97...}` *(le modèle classifie le message comme spam avec une forte probabilité)* |
| POST | `/api/analyser` | `{"texte":"   "}` (texte vide/espaces) | 422 | `{"status":422,"message":"Le texte doit contenir entre 1 et 1000 caractères."}` |

> Remarque : la route `/api/analyser` attend un champ JSON `texte` (1 à 1000 caractères). Un texte vide ou composé uniquement d'espaces est rejeté avec un code 422.

### 4. Correspondance avec le projet Android

- **Interface Java qui décrit les appels** : `com.supptic.spamguard.network.ApiService` (interface Retrofit annotée `@GET` / `@POST`).
- **Classe Java correspondant à la réponse de `/api/analyser`** : `com.supptic.spamguard.model.ReponseAnalyse` (champs `spam`, `label`, `probabiliteSpam` mappé depuis `probabilite_spam` via `@SerializedName`).
- Autres correspondances utiles : `RequeteAnalyse` (corps envoyé à `/api/analyser`), `InfosModele` (réponse de `/api/modele`), `EtatServeur` (réponse de `/api/sante`, ajouté en Partie C).

---

## Partie B — Faire pointer l'app vers le serveur

### Modification effectuée

- **Une seule ligne modifiée** dans `android/app/src/main/java/com/supptic/spamguard/network/RetrofitClient.java` :
  - avant : `private static final String BASE_URL = "http://10.0.2.2:8000/";`
  - après : `private static final String BASE_URL = "https://spamguard.sikapal.org/";`

### Nettoyage

- `AndroidManifest.xml` : la permission `android.permission.INTERNET` est conservée (indispensable). Aucune configuration de sécurité réseau HTTP local (`networkSecurityConfig` / `usesCleartextTraffic`) n'était présente, donc rien à retirer.
- Le dossier `res/xml/` ne contenait pas de `network_security_config.xml` (seulement `backup_rules.xml` et `data_extraction_rules.xml`), donc rien à supprimer.

### Indice — URL de base sans `/` final

Retrofit exige que la `baseUrl` se termine par `/`. Si on l'oublie (ex. `https://spamguard.sikapal.org`), Retrofit lève une exception au démarrage lors de la création du client :

```
IllegalArgumentException: baseUrl must end in /
```

(L'application plante au moment de construire le `Retrofit` si la barre finale est absente.)

### Icône

L'icône de l'application (adaptive icon) a été personnalisée (`ic_launcher_background.xml` / `ic_launcher_foreground.xml`) avec les couleurs de la marque SpamGuard et un motif bouclier.

---

## Partie C — Intégration de `GET /api/sante` (MVVM)

Fichiers modifiés/ajoutés (en suivant la chaîne `MainActivity -> AnalyseViewModel -> AnalyseRepository -> ApiService -> GET /api/sante`) :

1. `model/EtatServeur.java` *(nouveau)* : classe avec le champ `statut` et le getter `getStatut()`, correspondant au JSON `{"statut":"ok"}`.
2. `network/ApiService.java` : méthode `@GET("api/sante") Call<EtatServeur> verifierSante();`
3. `data/AnalyseRepository.java` : méthode `verifierServeur(Rappel<EtatServeur> rappel)` qui réutilise `executer(...)` (même forme que `infosModele(...)`).
4. `viewmodel/AnalyseViewModel.java` : `MutableLiveData<Resultat<EtatServeur>> etatServeur`, getter `getEtatServeur()`, et méthode `verifierServeur()` qui publie d'abord `CHARGEMENT` puis délègue au repository.
5. `ui/MainActivity.java` : observation de `getEtatServeur()` pour mettre à jour la pastille (CHARGEMENT -> « Vérification… », fond `on_primary_20` ; SUCCES + statut `"ok"` -> « Serveur en ligne », fond vert `safe` ; ERREUR -> « Serveur hors ligne », fond rouge `danger`). Vérification déclenchée dans `onResume()` et au clic sur la pastille. **Aucun appel Retrofit dans l'Activity.**
6. `res/layout/activity_main.xml` : ajout du `Chip` `chipServeur` sous le sous-titre de l'en-tête.

---

## Partie D — Comprendre les erreurs réseau

### Modification effectuée

Dans `AnalyseRepository.onFailure(...)`, le message affiché contient désormais le nom de l'exception et son message, et l'erreur est journalisée :

```java
String detail = t.getClass().getSimpleName() + " : " + (t.getMessage() != null ? t.getMessage() : "aucun message");
Log.e(TAG, "Echec appel réseau", t);
rappel.surResultat(Resultat.erreur(detail));
```

### Tableau des erreurs provoquées

| # | Situation provoquée | Méthode appelée (`onResponse` ou `onFailure`) | Message / exception obtenue | Explication en une phrase |
|---|---|---|---|---|
| 1 | Téléphone en mode avion | `onFailure` | `UnknownHostException : Unable to resolve host "spamguard.sikapal.org": No address associated with hostname` (ou `ConnectException`) | Sans réseau, la résolution DNS échoue avant même d'établir une connexion HTTP, donc Retrofit déclenche `onFailure`. |
| 2 | Faute de frappe dans le nom de domaine (ex. `spamguard.sikapaal.org`) | `onFailure` | `UnknownHostException : Unable to resolve host "spamguard.sikapaal.org": No address associated with hostname` | Le nom de domaine n'existe pas, la résolution DNS échoue et l'appel échoue côté client (`onFailure`). |
| 3 | URL en `http://` au lieu de `https://` | `onFailure` | `IOException : CLEARTEXT communication to spamguard.sikapal.org not permitted by network security policy` | Depuis Android 9, le trafic HTTP en clair est bloqué par défaut par la politique de sécurité réseau, la requête est refusée localement. |
| 4 | Chemin erroné dans ApiService (`api/sant`) | `onResponse` | `Erreur 404` (le serveur renvoie `{"detail":"Not Found"}`, code 404) | Le serveur est joignable mais la route n'existe pas : HTTP répond avec un code d'erreur (404), ce qui passe par `onResponse` (réponse reçue, mais non `isSuccessful()`). |
| 5 | Analyse d'un texte composé uniquement d'espaces, envoyé sans vérification côté app | `onResponse` | `Le texte doit contenir entre 1 et 1000 caractères.` (code 422) | Le serveur valide l'entrée et rejette le texte vide avec un 422 ; la réponse HTTP arrive bien (donc `onResponse`), et `messageErreur()` extrait le champ `message` du JSON. |

> Notes : les cas 1–3 sont des erreurs de transport/réseau (pas de réponse HTTP) => `onFailure`. Les cas 4–5 sont des réponses HTTP d'erreur du serveur => `onResponse` avec `isSuccessful() == false`.

---

## Questions de compréhension

**1. Pour passer de l'API locale à l'API hébergée, une seule ligne Java a changé. Pourquoi le reste du code (modèles, ViewModel, écrans) n'a-t-il pas eu besoin d'être modifié ?**

Parce que l'application est structurée en couches avec des responsabilités séparées (MVVM + Repository). L'URL de base est centralisée dans un seul point (`RetrofitClient`). Les modèles Java décrivent le *format* des données JSON (le contrat de l'API), le ViewModel expose l'état à l'UI, et les écrans observent des `LiveData` : aucun d'eux ne connaît l'adresse du serveur. Comme l'API hébergée expose les mêmes routes et le même format JSON que l'API locale, seul le point de configuration de l'URL change.

**2. Pourquoi l'adresse `10.0.2.2` fonctionnait-elle dans l'émulateur, mais pas sur un vrai téléphone ?**

`10.0.2.2` est une adresse spéciale fournie par l'émulateur Android pour désigner la machine hôte (le PC qui fait tourner l'émulateur). Sur un vrai téléphone, `10.0.2.2` ne pointe vers rien de particulier (ce n'est pas le PC) : le téléphone n'atteint donc pas le serveur lancé sur le PC. Il faut une adresse réellement accessible sur le réseau (une IP publique/domaine comme `spamguard.sikapal.org`, ou l'IP locale du PC sur le même Wi-Fi).

**3. Quelle est la différence entre un appel qui arrive dans `onFailure` et une réponse 404 ou 422 qui arrive dans `onResponse` ?**

- `onFailure` : la requête n'a pas abouti à une réponse HTTP exploitable (pas de réseau, DNS impossible, timeout, connexion refusée, TLS/cleartext bloqué, etc.). L'échec se produit au niveau du transport.
- `onResponse` avec 404/422 : le client a bien contacté le serveur et reçu une réponse HTTP. Le serveur signale une erreur applicative (404 = ressource/route inexistante, 422 = donnée invalide). Retrofit considère qu'il y a une « réponse », donc il appelle `onResponse` ; c'est à nous de vérifier `response.isSuccessful()` pour distinguer succès (2xx) et erreur.

**4. Pourquoi n'avez-vous plus besoin du fichier `network_security_config.xml` ?**

Ce fichier servait à autoriser explicitement le trafic HTTP en clair (cleartext) vers l'adresse locale (`10.0.2.2`) pendant le développement, car Android bloque le HTTP par défaut. L'API hébergée est servie en HTTPS (`https://spamguard.sikapal.org`), qui est sécurisé et autorisé par défaut par Android : la dérogation de sécurité réseau n'est donc plus nécessaire.

---

## Captures d'écran (prises sur téléphone réel)

- Pastille verte « Serveur en ligne » (Wi-Fi/4G, serveur joignable) :

  ![Serveur en ligne](captures/capture_serveur_en_ligne.jpg)

- Pastille rouge « Serveur hors ligne » (mode avion) :

  ![Serveur hors ligne](captures/capture_serveur_hors_ligne.jpg)

> Captures prises sur un vrai téléphone, conformément à l'énoncé.


