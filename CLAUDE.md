# Gens Simulator - Documentation Technique

## Vue d'ensemble
Simulateur d'évolution génétique parallélisé utilisant une approche par familles de gènes. Simule l'évolution darwinienne avec mutations, duplications, morts et contraintes environnementales.

## Architecture

### Modèle de données

#### Gen (record)
```java
Gen(double spawnRate, double deathRate, double mutationRate, double duplicationRate)
```
- **spawnRate** : Taux d'apparition spontanée (génération 0 uniquement)
- **deathRate** : Taux de mortalité (min: 0.001, toujours actif)
- **mutationRate** : Probabilité de mutation lors de la duplication
- **duplicationRate** : Probabilité de duplication
- Valeurs entre [0.001, 0.999] pour éviter 0 et 1

**Méthode clé : `mutate()`**
- Crée un nouveau Gen avec des taux légèrement modifiés (±10% variance)
- Préserve l'hérédité génétique (mutation progressive, pas aléatoire totale)
- `spawnRate` mis à 0.0 (seule la génération 0 peut apparaître spontanément)
- `deathRate` garantit minimum 0.001

#### GeneFamily
```java
GeneFamily(Gen prototype, long count, int parentFamilyId)
```
- **prototype** : Le génotype de la famille
- **count** : Nombre d'individus avec ce génotype exact
- **familyId** : ID unique auto-incrémenté
- **parentFamilyId** : ID de la famille parente (pour tracer les mutations)

### Logique de simulation

#### Processus par step (pour chaque famille)
1. **Génération spontanée** : Si génération 0, peut apparaître spontanément (si environnement non saturé)
2. **Pour chaque individu de la famille** :
   - **Mort** : Vérifie le taux de mortalité
   - **Survie** : Si survit, compte comme survivant
   - **Duplication** : Si environnement non saturé, peut se dupliquer
     - **Si duplication réussie** :
       - **Mutation** : Crée une nouvelle famille mutée (nouveau génotype)
       - **Duplication simple** : Reste dans la même famille

#### Traitement parallèle
- **5 threads** par défaut
- Chaque famille est traitée indépendamment en parallèle
- Les résultats sont collectés et agrégés après

#### Fusion des familles (mergeFamilies)
- Fusionne les familles avec le **même génotype exact**
- Préserve l'ID de la première famille rencontrée
- Additionne les counts

### Contrainte environnementale

**Capacité : 1 000 000 individus**

Quand `population >= 1M` :
- ❌ Pas d'apparition spontanée
- ❌ Pas de duplication
- ❌ Pas de mutation (car mutations = duplications mutées)
- ✅ Mort continue normalement

→ La population ne peut que décroître jusqu'à repasser sous le seuil

## Caractéristiques importantes

### Hérédité génétique
Les mutations sont **progressives**, pas aléatoires :
- Une mutation modifie légèrement les taux du parent (±10%)
- Permet de voir l'évolution des lignées génétiques
- Les familles apparentées ont des caractéristiques similaires

### Optimisation mémoire
Au lieu de stocker 1M d'objets Gen individuels :
- **Stockage par famille** : 1 prototype + 1 compteur
- Exemple : 100 000 familles au lieu de 1M d'objets
- Gain mémoire et performance considérable

### Thread-safety
- `AtomicLong` pour les compteurs partagés
- Chaque thread a son propre `Random`
- Pas de `CopyOnWriteArrayList` (trop lent)
- Les résultats sont collectés après traitement parallèle

## Classes principales

### Simulator
- Gère la liste des familles
- Orchestre la simulation step-by-step
- Parallélise le traitement des familles
- Fusionne les familles identiques

### Compute
- Calcule les statistiques post-simulation
- **Statistique principale** : Famille avec le plus de mutations directes
  - Compte combien de familles ont ce `familyId` comme `parentFamilyId`
  - Indique quelle lignée a été la plus "innovante" génétiquement

## Configuration typique

```java
Gen originalGen = new Gen(0.01, 0.02, 0.05, 0.05);
simulator.addFamily(new GeneFamily(originalGen, 1, 0));
simulator.simulate(250, originalGen);
```

- **spawn** : 1% (apparition spontanée)
- **death** : 2% (mortalité)
- **mutation** : 5% (lors de duplication)
- **duplication** : 5% (réplication)
- **Steps** : 250 générations
- **Population initiale** : 1 individu génération 0

## Points d'attention

### Bug potentiel évité
⚠️ Ne JAMAIS utiliser `.toList()` directement sur un stream si la liste doit être modifiable
```java
// ❌ Mauvais - liste immutable
families = stream.toList();

// ✅ Bon - liste mutable
families = new ArrayList<>(stream.toList());
```

### Pourquoi plusieurs familles mutées ?
Chaque appel à `mutate()` génère des taux **aléatoires différents** :
- 100 mutations = 100 familles différentes avec des génotypes uniques
- C'est voulu : simule la diversité génétique naturelle
- `mergeFamilies()` ne les fusionnera que si par hasard deux ont exactement les mêmes taux (quasi impossible)

## Évolutions futures possibles
- [ ] Capacité environnementale configurable
- [ ] Taux de mutation variable selon l'environnement
- [ ] Graphiques d'évolution temporelle
- [ ] Export des arbres généalogiques
- [ ] Sélection naturelle (fitness fonction)
- [ ] Interactions entre familles (prédation, symbiose)