package nz.fitness.tracker;

// Editable starting ranges, not prescriptions. Goals and logged food are independent.
final class TrainingCoach {
 static final String[] GOALS={"General fitness","Strength","Muscle growth","Muscular endurance"};
 static final int[][] RANGES={{8,12,10},{5,8,6},{8,12,10},{12,15,12}};
 static int goal(int wanted){return wanted>=0&&wanted<GOALS.length?wanted:0;}
 static int reps(int wanted){return RANGES[goal(wanted)][2];}
 static String range(int wanted){int[] a=RANGES[goal(wanted)];return a[0]+"–"+a[1];}
 static String energy(int kcal,int entries,int target){
  if(entries==0)return "No food logged yet. Add a meal or snack when you’re ready.";
  if(target<=0)return "This is your logged intake so far today. A calorie target is optional.";
  if(kcal==target)return "Your log matches your chosen reference today.";
  int diff=Math.abs(target-kcal);
  return String.format(java.util.Locale.getDefault(),"Logged intake is %,d kcal %s your chosen reference. This doesn’t change your workout.",diff,kcal<target?"below":"above");
 }
}
