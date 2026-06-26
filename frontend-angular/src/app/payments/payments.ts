import { HttpClient } from '@angular/common/http';
import { Component, OnInit, ViewChild } from '@angular/core';
import { MatPaginator } from '@angular/material/paginator';
import { MatSort } from '@angular/material/sort';
import { MatTableDataSource } from '@angular/material/table';
import { environment } from '../../environments/environment';
import { Students } from '../services/students';


@Component({
  selector: 'app-payments',
  standalone: false,
  templateUrl: './payments.html',
  styleUrl: './payments.css',
})
export class Payments implements OnInit {
  public payments : any;
  public dataSource:any;
  public clickedRows = new Set<any>();
  
  public displayedColumns= ['id','date','amount','type','status','firstName']; 
  
  @ViewChild(MatPaginator) paginator! : MatPaginator;
  @ViewChild(MatSort) sort! : MatSort;

  constructor( private studentsService : Students){

  }
  
  ngOnInit(): void {
    this.studentsService.getAllpayements()
  .subscribe({
    next: data =>{
        this.payments= data;
        this.dataSource = new MatTableDataSource(this.payments);
        this.dataSource.paginator = this.paginator;
        this.dataSource.sort = this.sort;
    },
    error : err =>{
      console.log(err);
    }
  })
  }

}
