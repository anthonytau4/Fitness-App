package nz.fitness.tracker;

import java.util.ArrayDeque;

final class BackTrail {
    private static final int LIMIT = 16;
    private final ArrayDeque<Integer> pages = new ArrayDeque<>();

    void reset() { pages.clear(); }

    void forward(int from,int to) {
        if(to==FitnessRoutes.HOME){reset();return;}
        if(from==to)return;
        if(pages.contains(to)){
            while(!pages.isEmpty()&&pages.removeLast()!=to){}
            return;
        }
        // Form/preview pages are drawn on demand and can't be reopened by ID.
        if(from==FitnessRoutes.DETAIL||from==FitnessRoutes.PERMISSIONS||from==FitnessRoutes.WORKOUT)return;
        if(!pages.isEmpty()&&pages.peekLast()==from)return;
        if(pages.size()==LIMIT)pages.removeFirst();
        pages.addLast(from);
    }

    int previous(int current,int detailFrom) {
        while(!pages.isEmpty()){
            int candidate=pages.removeLast();
            if(candidate!=current)return candidate;
        }
        return FitnessRoutes.back(current,detailFrom);
    }
}
