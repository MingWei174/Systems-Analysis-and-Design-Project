package model;

/** 欠款狀態類型，對應 State-chart Diagram 的三個狀態。 */
public enum DebtStatus {
    UNPAID,
    PENDING_CONFIRMATION,
    SETTLED
}
