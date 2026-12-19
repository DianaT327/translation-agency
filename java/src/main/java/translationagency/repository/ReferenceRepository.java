package translationagency.repository;

import translationagency.model.Language;
import translationagency.model.Specialization;

import java.util.List;

public interface ReferenceRepository {

    List<Language> findAllLanguages();

    List<Language> findActiveLanguages();

    List<Specialization> findAllSpecializations();

    List<Specialization> findActiveSpecializations();
}