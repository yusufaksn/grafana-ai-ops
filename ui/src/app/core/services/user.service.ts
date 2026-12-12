import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ApiResponse } from '../models/api-response';
import { User } from '../models/user';
import { CreateUserRequest } from '../models/create-user-request';
import { UpdateUserRequest } from '../models/update-user-request';

@Injectable({
  providedIn: 'root'
})
export class UserService {

  private readonly http = inject(HttpClient);
  private readonly url = '/api/users';

  getAll() {
    return this.http.get<ApiResponse<User[]>>(this.url);
  }

  create(request: CreateUserRequest) {
    return this.http.post<ApiResponse<User>>(this.url, request);
  }

  update(id: string, request: UpdateUserRequest) {
    return this.http.patch<ApiResponse<User>>(
      `${this.url}/${id}`,
      request
    );
  }

  delete(id: string) {
    return this.http.delete<Omit<ApiResponse<void>, 'data'>>(
      `${this.url}/${id}`
    );
  }
}