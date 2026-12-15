package com.miniakvaryum.game.feature.tasks;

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
    /** Placeholder of the reward guide behind the "?" of the task form (task #11). */
    static final String HELP_TODO = "TODO";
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
