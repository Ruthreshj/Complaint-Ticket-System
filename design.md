Ticket
id → Long
title → String
description → String
status → String (free text, e.g. OPEN, ASSIGNED, IN_PROGRESS, BLOCKED_BY_VENDOR)
resolutionNote → String (optional)
createdBy → Long (User ID reference)
assignedTo → Long (Admin ID reference, nullable)
createdAt → DateTime
updatedAt → DateTime

User
 (Reference Entity – minimal)
id → Long
name → String
email → String
role → Enum (USER, ADMIN)


APIS

1. Raise Ticket (User)

POST /api/tickets

2. Get All Tickets

GET /api/tickets

3.Get Ticket By ID

GET /api/tickets/{id}

4.Assign Ticket (Admin Only)

PUT /api/tickets/{id}/assign

5. Update Ticket Status

PUT /api/tickets/{id}/status

6. Resolve Ticket

PUT /api/tickets/{id}/resolve

7. Close Ticket

PUT /api/tickets/{id}/close


Key Rules
Only ADMIN can assign tickets
Status is free-text and can be updated by ADMIN or assigned EMPLOYEE
