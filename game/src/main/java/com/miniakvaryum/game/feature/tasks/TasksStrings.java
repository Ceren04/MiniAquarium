package com.miniakvaryum.game.feature.tasks;

import java.util.List;

/** User-visible texts of the task screens. */
final class TasksStrings {

    static final String TASKS_BUTTON = "Tasks";
    static final String CHILD_TITLE = "Tasks";
    static final String PARENT_TITLE = "Parent area";
    static final String DONE = "Done";
    static final String TO_DO = "To do";
    static final String WAITING_FOR_PARENTS = "Waiting for parents";
    static final String ALL_DONE = "All done! Wait for your parents.";
    /** Use with String.format: number of approved tasks. */
    static final String APPROVED_COUNT = "Completed: %d";
    static final String CREATE_TASK = "Create task";
    static final String EDIT = "Edit";
    static final String DELETE = "Delete";
    static final String APPROVE = "Approve";
    static final String REJECT = "Reject";
    static final String LOCK_AND_BACK = "Lock and go back";
    static final String TITLE_FIELD = "Title";
    static final String COINS_FIELD = "Coins";
    static final String FOOD_FIELD = "Food";
    static final String SAVE_CHANGES = "Save changes";
    static final String REWARD_FIELD = "Reward";
    /** Routines: tasks that come back every morning (D-127). */
    static final String ROUTINES_HEADER = "Every day (%d)";
    static final String NEW_ROUTINE_BUTTON = "+ Routine";
    static final String NEW_ROUTINE = "New routine";
    static final String EDIT_ROUTINE = "Edit routine";
    static final String SAVE_ROUTINE = "Save routine";
    static final String TIMES_FIELD = "Times a day";
    static final String ROUTINE_ONCE = "Every day";
    static final String ROUTINE_TIMES = "%d times a day";
    static final String ROUTINE_COMES_BACK = "Comes back every morning at 07:00.";
    static final String NO_ROUTINES = "No routines yet. Add one with + Routine.";
    static final String ROUTINE_SAVED = "Routine saved";
    static final String ROUTINE_DELETED = "Routine deleted";
    /** Several tasks of one routine in one row: "×2" (D-127). */
    static final String GROUP_COUNT = "×%d";
    /** A routine's task still waiting from an earlier day (D-128). */
    static final String YESTERDAY = "(yesterday)";
    static final String DAYS_AGO = "(%d days ago)";

    /** The reward guide behind the "?" of the task form (D-124). */
    static final String GUIDE_TITLE = "Reward guide";
    static final String GUIDE_QUESTION = "How many coins for a task?";
    static final String GUIDE_FOOD = "+%d food";
    static final String GUIDE_FOOTNOTE = "About 2 small and 1 medium task a day bring ~20 coins. A fish costs 80 to 200.";
    static final String TIER_SMALL = "Small";
    static final String TIER_SMALL_TIME = "A few minutes";
    static final List<String> TIER_SMALL_EXAMPLES = List.of("Brush teeth", "Make the bed", "Pack the school bag");
    static final String TIER_MEDIUM = "Medium";
    static final String TIER_MEDIUM_TIME = "15 to 30 minutes";
    static final List<String> TIER_MEDIUM_EXAMPLES = List.of("Tidy the room", "Homework", "Read 20 minutes");
    static final String TIER_BIG = "Big";
    static final String TIER_BIG_TIME = "An hour, or weekly";
    static final List<String> TIER_BIG_EXAMPLES = List.of("Clean the room well", "School project");
    static final String TIER_SPECIAL = "Special";
    static final String TIER_SPECIAL_TIME = "A goal for a week";
    static final List<String> TIER_SPECIAL_EXAMPLES = List.of("Keep the screen rule", "Learn a new skill");
    static final String CLOSE = "Close";
    static final String NEW_TASK_BUTTON = "+ New task";
    static final String TAB_TO_CHECK = "To check";
    static final String TAB_OPEN = "Open";
    static final String TAB_APPROVED = "Approved";
    static final String HINT_TO_CHECK = "Your child said \"done\". Check it in real life, then approve.";
    static final String HINT_OPEN = "Your child sees these tasks.";
    static final String HINT_APPROVED = "Coins and food were paid for these tasks.";
    static final String EMPTY_TO_CHECK = "Nothing to check right now";
    static final String EMPTY_OPEN = "No open tasks. Add one with + New task.";
    static final String EMPTY_APPROVED = "No approved tasks yet";
    static final String CANCEL = "Cancel";
    static final String NEW_TASK = "New task";
    static final String EDIT_TASK = "Edit task";
    static final String ALL_TASKS = "All tasks";
    static final String NO_TASKS = "No tasks yet";
    static final String STATUS_ACTIVE = "Open";
    static final String STATUS_PENDING = "Done? Check it";
    static final String STATUS_APPROVED = "Approved";
    static final String TASK_CREATED = "Task created";
    static final String TASK_SAVED = "Task saved";
    static final String APPROVED_MESSAGE = "Approved: +%d coins, +%d food";
    static final String ALREADY_APPROVED = "This task was already approved";
    /** Use with String.format: longest title, highest reward. */
    static final String INVALID_TASK = "Title 1 to %d characters, rewards 0 to %d";
    static final String NOT_POSSIBLE = "This is not possible for this task any more";
    static final String LOCKED = "The parent area is locked";

    private TasksStrings() {
    }
}
