import { textLink } from "@/features/account/form-parts";
import { operator } from "./operator";

export function ContactEmail() {
    return (
        <a href={`mailto:${operator.email}`} className={textLink}>
            {operator.email}
        </a>
    );
}
