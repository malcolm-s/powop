package org.powo.portal.view;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.powo.model.Description;
import org.powo.model.Taxon;
import org.powo.model.constants.DescriptionType;
import org.powo.portal.naturalLanguage.CsvResourceLoader;
import org.powo.portal.naturalLanguage.PhraseUtilities;
import org.springframework.context.MessageSource;

public class SummaryUses {

	private EnumMap<DescriptionType, String[]> descriptionTranslations = new CsvResourceLoader().loadDescriptions("uses.csv");
	
	private Map<DescriptionType, List<DescriptionType>> descriptionsBySuperType = new HashMap<DescriptionType,List<DescriptionType>>();
	
	private PhraseUtilities phraseUtils;
	
	private DescriptionType[] supertypes = { DescriptionType.usePoisons, DescriptionType.useAnimalFood,
			DescriptionType.useInvertebrateFood, DescriptionType.useFood, DescriptionType.useFuel,
			DescriptionType.useMedicines, DescriptionType.useEnvironmentalUse, DescriptionType.useSocialUse,
			DescriptionType.useWeedImpact };

	
	private String usesByPreposition(){
		descriptionsBySuperType = phraseUtils.shortenDescToSuperType(descriptionsBySuperType);
		var usesByPreposition = new HashMap<String, Set<String>>();
		var phraseList = new ArrayList<String>();
		for(var list : descriptionsBySuperType.values()){
			for(var type : list){
				var fragment = descriptionTranslations.get(type);
				if(usesByPreposition.containsKey(fragment[2])){
					var sentenceObjects = usesByPreposition.get(fragment[2]);
					sentenceObjects.add(fragment[3].toLowerCase());
					usesByPreposition.put(fragment[2], sentenceObjects);
				}else{
					var sentenceObjects = new HashSet<String>();
					sentenceObjects.add(fragment[3].toLowerCase());
					usesByPreposition.put(fragment[2], sentenceObjects);
				}
			}
		}
		for(var entrySet : usesByPreposition.entrySet()){
			phraseList.add(String.format(entrySet.getKey(), phraseUtils.constructList(entrySet.getValue())));
		}
		var sentence = phraseUtils.constructList(phraseList);
		if(!sentence.isEmpty() && !sentence.startsWith("has")){
			sentence = "used " + sentence;
		}
		return sentence;
	}
	
	public String build(Taxon taxon, MessageSource messageSource){
		this.phraseUtils = new PhraseUtilities( messageSource);
		var taxonAndSynonyms = new HashSet<>(taxon.getSynonymNameUsages());
		taxonAndSynonyms.add(taxon);
		for(var item : taxonAndSynonyms){
			addDescriptions(item);
		}

		return usesByPreposition();
	}

	private void addDescriptions(Taxon item) {
		for(var description : item.getDescriptions()){
			addDescription(description);
		}
	}

	private void addDescription(Description description) {
		for(var type : description.getTypes()){
			for(var supertype : supertypes){
				if(type.isA(supertype)){
					descriptionsBySuperType
							.computeIfAbsent(supertype, key -> new ArrayList<DescriptionType>())
							.add(type);
				}
			}
		}
	}
	
}
