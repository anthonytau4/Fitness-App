package nz.fitness.tracker;
final class RepCoachTest {
 static void expect(boolean pass){if(!pass)throw new AssertionError();}
 public static void main(String[] args){
  expect(RepCoach.sameWeight("25.0","25"));
  expect(!RepCoach.sameWeight("25","27.5"));
  expect(!RepCoach.sameWeight("NaN","NaN")&&!RepCoach.sameWeight("",""));
  expect(RepCoach.suggested(10,7,true)==7);
  expect(RepCoach.suggested(10,7,false)==6);
  expect(RepCoach.suggested(10,14,true)==10);
  expect(RepCoach.suggested(10,1,false)==1);
  expect(RepCoach.suggested(10,0,false)==10);
  expect(RepCoach.nextWorkout(11,10,10,true)==11);
  expect(RepCoach.nextWorkout(10,10,10,true)==10);
  expect(RepCoach.nextWorkout(11,10,8,true)==8);
  expect(RepCoach.sameSession(8,5,true)==5);
  expect(RepCoach.sameSession(8,0,false)==8);
  System.out.println("Rep targets, weight matching and set adjustment passed");
 }
}
