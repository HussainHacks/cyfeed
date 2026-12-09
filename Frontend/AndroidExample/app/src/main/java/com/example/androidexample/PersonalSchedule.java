package com.example.androidexample;

import java.util.*;

/** Calendar/overlap rules use campus-local ISO times; unknown times are never invented. */
final class PersonalSchedule {
    static final class Entry {
        final long id; final String name, location, category, start, end; final boolean cancelled;
        Entry(long id,String name,String location,String category,String start,String end,boolean cancelled) {
            this.id=id;this.name=name;this.location=location;this.category=category;
            this.start=start;this.end=end;this.cancelled=cancelled;
        }
        boolean complete() {return EventSchedule.valid(start) && EventSchedule.valid(end) && compare(start,end)<0;}
    }
    static String normalized(String value) {
        if(!EventSchedule.valid(value)) return "";
        String seconds=value.length()==16 ? value+":00" : value.substring(0,19);
        String fraction=value.length()>19 ? value.substring(20) : "";
        return seconds+"."+(fraction+"000000000").substring(0,9);
    }
    static int compare(String a,String b) {return normalized(a).compareTo(normalized(b));}
    static boolean upcoming(Entry e,String now) {
        if(e.cancelled || !EventSchedule.valid(e.start)) return false;
        // Without an end, a started event cannot be claimed to still be ongoing.
        return e.complete() ? compare(e.end,now)>0 : compare(e.start,now)>0;
    }
    static boolean overlaps(Entry a,Entry b) {
        return a.id!=b.id && !a.cancelled && !b.cancelled && a.complete() && b.complete()
                && compare(a.start,b.end)<0 && compare(b.start,a.end)<0;
    }
    static boolean onDay(Entry e,String day) {
        if(!EventSchedule.valid(day+"T00:00:00") || !EventSchedule.valid(e.start)) return false;
        return e.complete() ? e.start.substring(0,10).compareTo(day)<=0 && compare(e.end,day+"T00:00:00")>0
                : e.start.startsWith(day);
    }
    static List<Entry> conflicts(Entry candidate,List<Entry> schedule) {
        List<Entry> result=new ArrayList<>();
        for(Entry e:schedule) if(overlaps(candidate,e))result.add(e);
        return result;
    }
    static List<Entry> sorted(List<Entry> entries) {
        List<Entry> result=new ArrayList<>(entries);
        result.sort((a,b)-> {
            boolean av=EventSchedule.valid(a.start),bv=EventSchedule.valid(b.start);
            if(av!=bv)return av?-1:1;
            int time=compare(a.start,b.start);
            return time!=0?time:Long.compare(a.id,b.id);
        });
        return result;
    }
    private PersonalSchedule(){}
}
