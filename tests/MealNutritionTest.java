package nz.fitness.tracker;
import java.util.Arrays;
public class MealNutritionTest {
    public static void main(String[] args){
        MealNutrition.Food pizza=MealNutrition.match("Neapolitan pizza");
        if(pizza==null||pizza.calories(150)!=399||pizza.protein(150)!=17.1)throw new AssertionError("portion scaling");
        if(MealNutrition.match("Chicken Tikka Masala")==null||MealNutrition.match("café au lait")==null)throw new AssertionError("aliases");
        if(MealNutrition.match("unknown mystery")!=null)throw new AssertionError("never fabricate a database match");
        if(!MealNutrition.suggestions(Arrays.asList("__background__","Pizza"),new byte[]{120,30}).isEmpty())throw new AssertionError("background rejection");
        if(!MealNutrition.suggestions(Arrays.asList("__background__","Pizza"),new byte[]{0,23}).isEmpty())throw new AssertionError("weak score");
        var top=MealNutrition.suggestions(Arrays.asList("__background__","/opaque","Neapolitan pizza","Hot dog"),new byte[]{1,(byte)142,(byte)125,118});
        if(top.size()!=2||!top.get(0).label().equals("Neapolitan pizza")||top.get(0).score()!=125/256.0)throw new AssertionError("ranked unsigned scores");
        if(MealNutrition.portion("175")!=175)throw new AssertionError("valid amount");
        try{MealNutrition.portion("0");throw new AssertionError("zero amount");}catch(IllegalArgumentException ignored){}
        try{MealNutrition.portion("2500");throw new AssertionError("too high");}catch(IllegalArgumentException ignored){}
        System.out.println("Verified portions, calorie/protein estimates, alternate labels, unknown and low-confidence handling.");
    }
}
