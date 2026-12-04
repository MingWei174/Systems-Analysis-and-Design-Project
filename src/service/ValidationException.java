package service;

/** 驗證例外：輸入不符合步驟 9 的規則時丟出，帶有要顯示在畫面上的錯誤訊息。 */
public class ValidationException extends Exception {
    public ValidationException(String message) {
        super(message);
    }
}
