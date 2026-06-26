export interface StudentModel{
    id:string,
    code: string,
    firstName : string,
    lastName:string,
    programId: string,
    photo: string
}

export interface PaymentModel{
    id : number,
    date: string,
    amount: number,
    type: PaymentType,
    status: PaymentStatus,
    file : string,
    student : StudentModel

}
export enum PaymentType {
    CASH, CHECK, TRANSFER, DEPOSIT
}
export enum PaymentStatus {
    CREATED, VALIDATED, REJECTED
}