// INTERFACE: a promise with no code. Any payment type must have isEnough() and getChange(), and each type writes its own code
interface PaymentMethod {
    boolean isEnough(double total);

    double getChange(double total);
}

