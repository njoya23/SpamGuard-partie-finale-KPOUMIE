package com.supptic.spamguard.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.supptic.spamguard.data.AnalyseRepository;
import com.supptic.spamguard.data.Resultat;
import com.supptic.spamguard.model.Analyse;
import com.supptic.spamguard.model.EtatServeur;
import com.supptic.spamguard.model.InfosModele;
import com.supptic.spamguard.model.ReponseAnalyse;

import java.util.List;

public class AnalyseViewModel extends ViewModel {

    private final AnalyseRepository repository =
            AnalyseRepository.getInstance();

    private final MutableLiveData<Resultat<ReponseAnalyse>> analyse =
            new MutableLiveData<>();

    private final MutableLiveData<Resultat<InfosModele>> infos =
            new MutableLiveData<>();

    private final MutableLiveData<Resultat<EtatServeur>> etatServeur =
            new MutableLiveData<>();

    public LiveData<Resultat<ReponseAnalyse>> getAnalyse() {
        return analyse;
    }

    public void analyser(String texte) {
        analyse.setValue(Resultat.chargement());
        repository.analyser(texte, analyse::setValue);
    }

    public LiveData<List<Analyse>> getHistorique() {
        return repository.getHistorique();
    }

    public void viderHistorique() {
        repository.viderHistorique();
    }

    public LiveData<Resultat<InfosModele>> getInfos() {
        return infos;
    }

    public void chargerInfos() {
        infos.setValue(Resultat.chargement());
        repository.infosModele(infos::setValue);
    }

    public LiveData<Resultat<EtatServeur>> getEtatServeur() {
        return etatServeur;
    }

    public void verifierServeur() {
        etatServeur.setValue(Resultat.chargement());
        repository.verifierServeur(etatServeur::setValue);
    }
}
