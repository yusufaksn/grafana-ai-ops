import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';

import {
  MAT_DIALOG_DATA,
  MatDialogModule,
  MatDialogRef
} from '@angular/material/dialog';

import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';

interface ConversationDialogData {
  mode: 'rename' | 'delete';
  title: string;
}

@Component({
  selector: 'app-conversation-dialog',
  imports: [
    FormsModule,
    MatDialogModule,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule
  ],
  templateUrl: './conversation-dialog.html',
  styleUrl: './conversation-dialog.scss'
})
export class ConversationDialog {

  private readonly dialogRef = inject(
    MatDialogRef<ConversationDialog, string | boolean>
  );

  readonly data = inject<ConversationDialogData>(MAT_DIALOG_DATA);

  title = this.data.title;

  confirm(): void {

    if (this.data.mode === 'delete') {
      this.dialogRef.close(true);
      return;
    }

    const title = this.title.trim();

    if (title) {
      this.dialogRef.close(title);
    }
  }
}
