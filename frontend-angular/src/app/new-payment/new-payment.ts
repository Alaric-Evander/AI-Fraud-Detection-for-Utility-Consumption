import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { PaymentType } from '../model/students.model';
import { Students } from '../services/students';

@Component({
  selector: 'app-new-payment',
  standalone: false,
  templateUrl: './new-payment.html',
  styleUrl: './new-payment.css',
})
export class NewPayment implements OnInit {

  paymentFormGroup!: FormGroup;
  studentCode!: string;
  paymentTypes: string[] = [];
  pdfFileUrl!: string;
  showProgress : boolean = false;

  constructor(
    private fb: FormBuilder,
    private activatedRoute: ActivatedRoute,
    private studentsService: Students
  ) { }
  ngOnInit() {
    for (let el in PaymentType) {
      let value = PaymentType[el];
      if (typeof value == 'string')
        this.paymentTypes.push(value);
    }
    this.studentCode = this.activatedRoute.snapshot.params['studentCode'];
    this.paymentFormGroup = this.fb.group(
      {
        date: this.fb.control(''),
        amount: this.fb.control(''),
        type: this.fb.control(''),
        studentCode: this.fb.control(this.studentCode),
        fileSource: this.fb.control(''),
        fileName: this.fb.control(''),
      }
    );
  }

  selectFile(event: any) {
    if (event.target.files.length > 0) {
      let file = event.target.files[0];
      this.paymentFormGroup.patchValue({
        fileSource: file,
        fileName: file.name
      });
      this.pdfFileUrl = window.URL.createObjectURL(file);
    }
  }

  savePayment() {
    this.showProgress =  true;
    const formData: FormData = new FormData();
    let date: Date = new Date(this.paymentFormGroup.value.date);
    let formattedDate: string = date.getDate() + "/" + (date.getMonth() + 1) + '/' + date.getFullYear();
    console.log(formattedDate)
    formData.set('type', this.paymentFormGroup.value.type);
    formData.set('file', this.paymentFormGroup.get('fileSource')!.value);
    formData.set("amount", this.paymentFormGroup.value.amount);
    formData.set("date", formattedDate);
    formData.set("studentCode", this.paymentFormGroup.value.studentCode);

    this.studentsService.savePayment(formData).subscribe(
      {
        next: data => {
          this.showProgress = false;
          alert('Payment saved successfully');
        },
        error: err => {
          console.log(err);
        }
      }
    );

  }

  afterLoadComplete($event : import("pdfjs-dist/types/src/display/api").PDFDocumentProxy){}
}
