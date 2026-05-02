package entity;

import lombok.Getter;

import static java.util.Objects.isNull;

@Getter
public enum Features {
    TRAILERS("Trailers"),
    COMMETARIES("Commentaries"),
    DELETED_SCENES("Deleted Scenes"),
    BEHEIND_THE_SCENES("Behind the Scenes");


    private final String value;

    Features(String value) {
        this.value = value;
    }

    public static Features getFeatureByValue(String value){
        if(isNull(value) || value.isEmpty()){
            return null;
        }

        Features[] features = Features.values();
        for(Features features1 : features){
            if(features1.value.equals(value)){
                return features1;
            }
        }
        return null;
    }
}
