import { Component, Input, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ChatService, ChatResponse } from '../../core/chat.service';

interface ChatMessage {
  role: 'ai' | 'user';
  content: string;
  timestamp: Date;
  suggestedAction?: string;
  status?: string;
  executionResult?: any;
  approvalId?: string;
  riskLevel?: string;
  reasoning?: string;
  confidence?: number;
}

interface CommandSuggestions {
  commonCommands?: string[];
  roleSpecificCommands?: string[];
  userRole?: string;
  message?: string;
}

@Component({
  selector: 'app-chat-bot',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './chat-bot.component.html',
  styleUrls: ['./chat-bot.component.css']
})
export class ChatBotComponent implements OnInit {
  @Input() userRole = 'USER';

  private chatService = inject(ChatService);

  isOpen = false;
  isLoading = false;
  userInput = '';
  availableCommands: CommandSuggestions = {};
  showCommandSuggestions = false;
  messages: ChatMessage[] = [
    {
      role: 'ai',
      content: 'Vision Governance Platform active. I can assist with user management and audit analysis.',
      timestamp: new Date()
    }
  ];

  ngOnInit() {
    this.loadAvailableCommands();
  }

  toggleChat() {
    this.isOpen = !this.isOpen;
    if (this.isOpen) {
      this.showCommandSuggestions = true;
      setTimeout(() => this.scrollToBottom(), 50);
    } else {
      this.showCommandSuggestions = false;
    }
  }

  loadAvailableCommands() {
    this.chatService.getAvailableCommands().subscribe({
      next: (response) => {
        this.availableCommands = response;
        console.log('Available commands loaded:', this.availableCommands);
      },
      error: (error) => {
        console.error('Failed to load commands:', error);
      }
    });
  }

  insertCommand(command: string) {
    this.userInput = command;
    this.showCommandSuggestions = false;
    // Auto-send if it's a simple command
    setTimeout(() => this.sendMessage(), 100);
  }

  sendMessage() {
    const text = this.userInput.trim();
    if (!text || this.isLoading) {
      return;
    }

    this.messages.push({ role: 'user', content: text, timestamp: new Date() });
    this.userInput = '';
    this.isLoading = true;
    this.showCommandSuggestions = false;
    this.scrollToBottom();

    this.chatService.sendMessage(text, this.userRole).subscribe({
      next: (response: ChatResponse) => {
        this.messages.push({
          role: 'ai',
          content: response.response || 'No answer available.',
          timestamp: new Date(),
          suggestedAction: response.suggestedAction,
          status: response.status,
          executionResult: response.executionResult,
          approvalId: response.approvalId,
          riskLevel: response.riskLevel,
          reasoning: response.reasoning,
          confidence: response.confidence
        });
        this.isLoading = false;
        this.scrollToBottom();
      },
      error: (error) => {
        console.error('AI Error:', error);
        const backendError = error?.error;
        const message = backendError?.response || backendError?.error || error?.message || 'Governance service unavailable.';
        this.messages.push({
          role: 'ai',
          content: message,
          timestamp: new Date(),
          status: backendError?.status || 'ERROR',
          riskLevel: backendError?.riskLevel,
          reasoning: backendError?.reasoning,
          confidence: backendError?.confidence
        });
        this.isLoading = false;
        this.scrollToBottom();
      }
    });
  }

  approve(message: ChatMessage, approved: boolean) {
    if (!message.approvalId) {
      return;
    }

    this.chatService.approveAction(message.approvalId, approved).subscribe({
      next: (result) => {
        message.status = approved ? 'EXECUTED' : 'REJECTED';
        message.executionResult = result.result;
        this.scrollToBottom();
      },
      error: (err) => {
        console.error('Approval Error:', err);
      }
    });
  }

  scrollToBottom() {
    setTimeout(() => {
      const scrollContainer = document.querySelector('.chat-scroll-container');
      if (scrollContainer) {
        scrollContainer.scrollTop = scrollContainer.scrollHeight;
      }
    }, 100);
  }
}
