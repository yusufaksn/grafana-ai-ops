import { CreateUserRequest } from './create-user-request';

export type UpdateUserRequest =
  Omit<CreateUserRequest, 'password'> & {
    password?: string;
  };