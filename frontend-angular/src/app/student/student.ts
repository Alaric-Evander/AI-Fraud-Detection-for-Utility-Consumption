import { Component, OnInit, ViewChild } from '@angular/core';
import { Students } from '../services/students';
import { StudentModel } from '../model/students.model';
import { MatPaginator } from '@angular/material/paginator';
import { MatSort } from '@angular/material/sort';
import { MatTableDataSource } from '@angular/material/table';
import { Router } from '@angular/router';


@Component({
  selector: 'app-student',
  standalone: false,
  templateUrl: './student.html',
  styleUrl: './student.css',
})
export class Student implements OnInit {

  students!: Array<StudentModel>;
  public StudentdataSource: any;
  public clickedRows = new Set<any>();

  public displayedColumns = ['id', 'firstName', 'lastName', 'code', 'programId', 'payments'];

  @ViewChild(MatPaginator) paginator!: MatPaginator;
  @ViewChild(MatSort) sort!: MatSort;
  constructor(private studentsService: Students, private router: Router) { }

  ngOnInit() {
    this.studentsService.getStudents().subscribe(
      {
        next: data => {
          this.students = data;
          this.StudentdataSource = new MatTableDataSource(this.students);
          this.StudentdataSource.paginator = this.paginator;
          this.StudentdataSource.sort = this.sort;
        },
        error: err => {
          console.log(err);
        }
      }
    )
  }

  studentPayments(student : StudentModel){
    this.router.navigateByUrl('/admin/student-details/'+student.code);
  }

}
