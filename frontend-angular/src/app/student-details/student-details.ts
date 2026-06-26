import { Component, OnInit, ViewChild } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Students } from '../services/students';
import { PaymentModel } from '../model/students.model';
import { MatTableDataSource } from '@angular/material/table';
import { MatPaginator } from '@angular/material/paginator';
import { MatSort } from '@angular/material/sort';

@Component({
  selector: 'app-student-details',
  standalone: false,
  templateUrl: './student-details.html',
  styleUrl: './student-details.css',
})
export class StudentDetails implements OnInit {
  studentCode!: string;
  studentPayments!: Array<PaymentModel>;
  paymentsDataSource = new MatTableDataSource<PaymentModel>();
  public displayedColumns = ['id', 'date', 'amount', 'type', 'status', 'firstName'];
  @ViewChild(MatPaginator) paginator!: MatPaginator;
  @ViewChild(MatSort) sort!: MatSort;

  constructor(
    private route: ActivatedRoute,
    private studentService: Students,
    private router : Router
  ) { }

  ngOnInit(): void {
    this.studentCode = this.route.snapshot.params['code'];
    this.studentService.getStudentPayments(this.studentCode).subscribe(
      {
        next: data => {
          this.studentPayments = data;
          this.paymentsDataSource.data = data;
          this.paymentsDataSource.paginator = this.paginator;
          this.paymentsDataSource.sort = this.sort;
        },
        error: err => {
          console.log(err);
        }
      }
    );
  }

    newPayment() {
    this.router.navigateByUrl("/admin/new-payment/"+this.studentCode)
  }

}
