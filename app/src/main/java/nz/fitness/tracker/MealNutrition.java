package nz.fitness.tracker;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Typical prepared-food references, not a measurement of the pictured recipe. */
final class MealNutrition {
    record Food(String name,int kcal100,double protein100,int typicalGrams,String aliases) {
        int calories(int grams){return (int)Math.round(kcal100*(grams/100.0));}
        double protein(int grams){return Math.round(protein100*(grams/100.0)*10)/10.0;}
        @Override public String toString(){return name;}
    }
    record Guess(String label,double score) {}
    static final List<Food> FOODS=java.util.Collections.unmodifiableList(java.util.Arrays.asList(
        f("Cheese pizza",266,11.4,110,"pizza|margherita pizza|neapolitan pizza|sicilian pizza"),
        f("Deep-dish pizza",275,11.5,165,"chicago style pizza|deep dish pizza"),
        f("Pepperoni pizza",285,12,115,"pepperoni pizza"),
        f("Burger",257,13.2,175,"hamburger|cheeseburger|veggie burger|black bean burger|burger"),
        f("Hot dog with bun",249,9.4,130,"hot dog|chicago style hot dog|chili dog|cheese dog"),
        f("Lobster roll",214,13,170,"lobster roll"),
        f("Quiche",284,10.8,140,"quiche|quiche lorraine"),
        f("Chicken burger or sandwich",239,15.2,175,"chicken sandwich|chicken burger"),
        f("Fish and chips",236,9.8,320,"fish and chips"),
        f("Chips or fries",312,3.4,120,"french fries|chips|potato wedges|curly fries"),
        f("Battered fish",227,14.6,160,"fried fish|battered fish|fish fry"),
        f("Cooked salmon",206,22.1,150,"salmon|grilled salmon|smoked salmon"),
        f("Cooked chicken breast",165,31,150,"chicken breast|roast chicken|grilled chicken"),
        f("Fried chicken",269,23,160,"fried chicken|chicken wings|buffalo wing|chicken nugget|chicken fingers"),
        f("Cooked beef steak",237,27,150,"steak|beefsteak|rib eye steak|roast beef"),
        f("Cooked lamb",258,25.6,150,"roast lamb|lamb chop|lamb chops|rack of lamb"),
        f("Meat pie",265,9.2,180,"meat pie|steak pie|mince pie|steak and kidney pie|tourtière"),
        f("Sausage roll",329,10.5,110,"sausage roll|pigs in a blanket"),
        f("Boiled or poached eggs",155,12.6,100,"egg|boiled egg|poached egg|hard boiled egg"),
        f("Fried eggs",196,13.6,100,"fried egg|eggs sunny side up"),
        f("Omelette or scrambled eggs",154,10.6,145,"omelette|omelet|scrambled eggs"),
        f("Sushi rolls",148,5.5,180,"sushi|makizushi|california roll|sushi roll"),
        f("Nigiri sushi",148,8.2,140,"nigiri|nigirizushi"),
        f("Cooked white rice",130,2.7,160,"white rice|steamed rice|cooked rice"),
        f("Fried rice",170,5.2,220,"fried rice|egg fried rice|yangzhou fried rice|nasi goreng|com chien"),
        f("Rice and chicken bowl",157,12.2,325,"chicken rice|hainanese chicken rice|chicken and rice"),
        f("Chicken curry",158,12.2,250,"chicken curry|butter chicken|chicken tikka masala|chicken korma|chicken karahi"),
        f("Dahl or lentil curry",114,6.5,225,"dal|dahl|dal makhani|lentil curry|lentil soup"),
        f("Cooked pasta",158,5.8,185,"pasta|spaghetti|linguine|penne"),
        f("Pasta with meat sauce",151,7.7,300,"spaghetti alla bolognese|spaghetti bolognese|spaghetti with meatballs|bolognese sauce|pasta bolognese"),
        f("Mac and cheese",164,6.1,250,"macaroni and cheese|mac and cheese|macaroni cheese"),
        f("Lasagne",160,9.5,260,"lasagna|lasagne"),
        f("Ramen or noodle soup",77,4.1,500,"ramen|pho|udon|noodle soup|wonton noodles"),
        f("Pad Thai",153,6.7,300,"pad thai|phat thai"),
        f("Dumplings",199,8.6,180,"dumpling|jiaozi|gyoza|momo|wonton|potsticker"),
        f("Filled sandwich",243,10.8,170,"sandwich|club sandwich|grilled cheese sandwich|ham sandwich|toastie"),
        f("Burrito",191,8.8,290,"burrito|breakfast burrito|bean burrito"),
        f("Filled taco",225,10.5,115,"taco|tacos|fish taco"),
        f("Green salad, no dressing",26,1.5,150,"green salad|garden salad|salad|side salad"),
        f("Chicken Caesar salad",138,12.3,270,"caesar salad|chicken caesar salad"),
        f("Falafel",333,13.3,110,"falafel"),
        f("Hummus",166,7.9,75,"hummus|houmous"),
        f("Avocado toast",188,5.4,150,"avocado toast"),
        f("Porridge, cooked",71,2.5,235,"porridge|oatmeal|oat porridge"),
        f("Pancakes",227,6.4,145,"pancake|pancakes|hotcake|flapjack"),
        f("Waffle",291,7.9,105,"waffle|belgian waffle"),
        f("Croissant",406,8.2,65,"croissant"),
        f("Muffin",360,5.7,95,"muffin|blueberry muffin|bran muffin"),
        f("Chocolate cake",371,5.3,100,"chocolate cake|black forest gateau|chocolate brownie"),
        f("Cheesecake",321,5.5,115,"cheesecake|new york cheesecake"),
        f("Apple pie",237,1.9,125,"apple pie|apple crumble"),
        f("Ice cream",207,3.5,105,"ice cream|vanilla ice cream|ice cream sundae|gelato"),
        f("Banana",89,1.1,120,"banana"),
        f("Apple",52,.3,180,"apple"),
        f("Fruit salad",56,.7,190,"fruit salad"),
        f("Plain Greek yoghurt",73,9.9,170,"greek yogurt|greek yoghurt|strained yogurt"),
        f("Regular plain yoghurt",61,3.5,170,"yogurt|yoghurt|plain yogurt|plain yoghurt"),
        f("Fruit smoothie",63,.9,300,"smoothie|fruit smoothie|banana smoothie"),
        f("Protein shake (typical, check label)",63,8,300,"protein shake"),
        f("Flat white",53,3.0,200,"flat white|caffe latte|café au lait|latte|cappuccino"),
        f("Pavlova",255,3,100,"pavlova"),
        f("Lamington",395,4.5,70,"lamington")));
    private static Food f(String name,int kcal,double protein,int grams,String aliases){return new Food(name,kcal,protein,grams,aliases);}
    static String normalize(String name){
        return Normalizer.normalize(name.toLowerCase(Locale.ROOT),Normalizer.Form.NFD).replaceAll("\\p{M}","")
           .replaceAll("[^a-z0-9]+"," ").trim();
    }
    static Food match(String name){
        String target=normalize(name);
        for(Food f:FOODS){
            if(normalize(f.name()).equals(target))return f;
            for(String alias:f.aliases().split("\\|"))if(normalize(alias).equals(target))return f;
        }
        return null;
    }
    static List<Guess> suggestions(List<String> labels,byte[] scores){
        int count=Math.min(labels.size(),scores.length);
        if(count==0)return java.util.Collections.emptyList();
        int lead=0,leadScore=0;
        ArrayList<Guess> valid=new ArrayList<>();
        for(int i=0;i<count;i++){
            int n=Byte.toUnsignedInt(scores[i]);
            if(n>leadScore){lead=i;leadScore=n;}
            String text=labels.get(i).trim();
            if(i>0&&n>=10&&!text.startsWith("/")&&!text.startsWith("_")&&!text.isEmpty())
                valid.add(new Guess(text,n/256.0));
        }
        if(lead==0||leadScore<29||Byte.toUnsignedInt(scores[0])>=96)return java.util.Collections.emptyList();
        valid.sort((a,b)->Double.compare(b.score(),a.score()));
        return new ArrayList<>(valid.subList(0,Math.min(valid.size(),5)));
    }
    static int portion(String value){
        int grams=Integer.parseInt(value.trim());
        if(grams<1||grams>2000)throw new IllegalArgumentException();
        return grams;
    }
}
